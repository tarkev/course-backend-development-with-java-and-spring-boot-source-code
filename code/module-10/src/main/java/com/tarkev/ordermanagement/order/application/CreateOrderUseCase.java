package com.tarkev.ordermanagement.order.application;

import com.tarkev.ordermanagement.inventory.application.InventoryRepository;
import com.tarkev.ordermanagement.inventory.domain.InsufficientInventory;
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
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CreateOrderUseCase {

    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final OrderRepository orderRepository;
    private final Clock clock;

    public CreateOrderUseCase(ProductRepository productRepository,
            InventoryRepository inventoryRepository,
            OrderRepository orderRepository, Clock clock) {
        this.productRepository = productRepository;
        this.inventoryRepository = inventoryRepository;
        this.orderRepository = orderRepository;
        this.clock = clock;
    }

    @Transactional
    public Order execute(CreateOrderCommand command) {
        requireUniqueProducts(command.items());

        List<OrderItem> orderItems =
                command.items().stream().map(this::toOrderItem).toList();
        Order order = Order.create(OrderId.newId(), command.customerId(),
                orderItems, Instant.now(clock));

        consumeInventory(order.items());
        orderRepository.save(order);
        return order;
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
            boolean consumed = inventoryRepository
                    .consumeIfAvailable(item.productId(), item.quantity());
            if (!consumed) {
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
