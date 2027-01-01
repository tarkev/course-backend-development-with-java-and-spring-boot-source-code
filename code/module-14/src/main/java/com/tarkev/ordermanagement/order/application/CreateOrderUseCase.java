package com.tarkev.ordermanagement.order.application;

import com.tarkev.ordermanagement.inventory.application.InventoryRepository;
import com.tarkev.ordermanagement.inventory.domain.InsufficientInventory;
import com.tarkev.ordermanagement.order.application.CreateOrderResult.Outcome;
import com.tarkev.ordermanagement.order.domain.Order;
import com.tarkev.ordermanagement.order.domain.OrderId;
import com.tarkev.ordermanagement.order.domain.OrderItem;
import com.tarkev.ordermanagement.product.application.ProductNotFound;
import com.tarkev.ordermanagement.product.application.ProductRepository;
import com.tarkev.ordermanagement.product.domain.Product;
import com.tarkev.ordermanagement.product.domain.ProductId;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CreateOrderUseCase {

    private static final Logger log =
            LoggerFactory.getLogger(CreateOrderUseCase.class);

    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final OrderRepository orderRepository;
    private final IdempotencyRecordRepository idempotencyRecords;
    private final OrderMetrics orderMetrics;
    private final Clock clock;

    public CreateOrderUseCase(ProductRepository productRepository,
            InventoryRepository inventoryRepository,
            OrderRepository orderRepository,
            IdempotencyRecordRepository idempotencyRecords,
            OrderMetrics orderMetrics, Clock clock) {
        this.productRepository = productRepository;
        this.inventoryRepository = inventoryRepository;
        this.orderRepository = orderRepository;
        this.idempotencyRecords = idempotencyRecords;
        this.orderMetrics = orderMetrics;
        this.clock = clock;
    }

    @Transactional
    public CreateOrderResult execute(CreateOrderCommand command) {
        try {
            CreateOrderResult result = claimOrReplay(command);
            if (result.outcome() == Outcome.CREATED) {
                orderMetrics.recordCreatedAfterCommit();
            } else {
                orderMetrics.recordReplayedAfterCommit();
            }
            return result;
        } catch (RuntimeException failure) {
            orderMetrics.recordFailure(failure);
            throw failure;
        }
    }

    private CreateOrderResult claimOrReplay(CreateOrderCommand command) {
        requireUniqueProducts(command.items());
        RequestFingerprint fingerprint = RequestFingerprint.of(command.items());
        OrderId orderId = OrderId.newId();
        Instant now = Instant.now(clock);

        boolean claimed = idempotencyRecords.tryClaim(new IdempotencyRecord(
                command.customerId(), command.idempotencyKey(), fingerprint,
                orderId, now));
        if (!claimed) {
            return replay(command, fingerprint);
        }
        Order order = createOrder(command, orderId, now);
        return new CreateOrderResult(order, Outcome.CREATED);
    }

    private Order createOrder(CreateOrderCommand command, OrderId orderId,
            Instant createdAt) {
        List<OrderItem> orderItems =
                command.items().stream().map(this::toOrderItem).toList();
        Order order = Order.create(
                orderId, command.customerId(), orderItems, createdAt);
        consumeInventory(order.items());
        orderRepository.save(order);
        log.atInfo()
                .setMessage("Order created")
                .addKeyValue("event.action", "order_created")
                .addKeyValue("orderId", order.id().value())
                .addKeyValue("customerId", order.customerId().value())
                .addKeyValue("itemCount", order.items().size())
                .addKeyValue("totalCents", order.totalCents())
                .log();
        return order;
    }

    private CreateOrderResult replay(CreateOrderCommand command,
            RequestFingerprint fingerprint) {
        IdempotencyRecord existing = idempotencyRecords
                .find(command.customerId(), command.idempotencyKey())
                .orElseThrow(() -> new IllegalStateException(
                        "Claim conflict without a committed record"));
        if (!existing.fingerprint().equals(fingerprint)) {
            log.atInfo()
                    .setMessage("Idempotency key reused for a different request")
                    .addKeyValue("event.action", "idempotency_key_conflict")
                    .addKeyValue("orderId", existing.orderId().value())
                    .log();
            throw new IdempotencyKeyReused();
        }
        Order order = orderRepository
                .findOwnedById(existing.orderId(), command.customerId())
                .orElseThrow(() -> new IllegalStateException(
                        "Idempotency record points to a missing Order "
                                + existing.orderId().value()));
        log.atInfo()
                .setMessage("Order creation replayed")
                .addKeyValue("event.action", "order_creation_replayed")
                .addKeyValue("orderId", order.id().value())
                .log();
        return new CreateOrderResult(order, Outcome.REPLAYED);
    }

    private OrderItem toOrderItem(CreateOrderCommand.Item item) {
        Product product = productRepository.findById(item.productId())
                .orElseThrow(ProductNotFound::new);
        if (!product.isActive()) {
            throw new ProductNotOrderable();
        }
        return new OrderItem(
                product.id(), item.quantity(), product.priceCents());
    }

    private void consumeInventory(List<OrderItem> items) {
        List<OrderItem> inProductIdOrder = items.stream()
                .sorted(Comparator.comparing(
                        (OrderItem item) -> item.productId().value()))
                .toList();
        for (OrderItem item : inProductIdOrder) {
            if (!inventoryRepository.consumeIfAvailable(
                    item.productId(), item.quantity())) {
                throw new InsufficientInventory();
            }
        }
    }

    private static void requireUniqueProducts(
            List<CreateOrderCommand.Item> items) {
        Set<ProductId> productIds = new HashSet<>();
        for (CreateOrderCommand.Item item : items) {
            if (!productIds.add(item.productId())) {
                throw new DuplicateProductLine();
            }
        }
    }
}
