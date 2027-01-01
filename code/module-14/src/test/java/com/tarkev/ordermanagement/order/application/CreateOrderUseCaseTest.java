package com.tarkev.ordermanagement.order.application;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.tarkev.ordermanagement.inventory.application.InventoryRepository;
import com.tarkev.ordermanagement.inventory.domain.InsufficientInventory;
import com.tarkev.ordermanagement.order.domain.*;
import com.tarkev.ordermanagement.product.application.ProductRepository;
import com.tarkev.ordermanagement.product.domain.Product;
import com.tarkev.ordermanagement.product.domain.ProductId;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.*;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CreateOrderUseCaseTest {

    private static final Instant NOW = Instant.parse("2026-10-04T12:00:00Z");
    private static final CustomerId CUSTOMER = new CustomerId("customer-123");
    private static final IdempotencyKey KEY = new IdempotencyKey(
            UUID.fromString("565b1abc-16f8-4070-9c5a-53adff14b6a3"));

    private final ProductRepository productRepository =
            mock(ProductRepository.class);
    private final InventoryRepository inventoryRepository =
            mock(InventoryRepository.class);
    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private final IdempotencyRecordRepository idempotencyRecords =
            mock(IdempotencyRecordRepository.class);
    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final CreateOrderUseCase useCase = new CreateOrderUseCase(
            productRepository, inventoryRepository, orderRepository,
            idempotencyRecords, new OrderMetrics(registry),
            Clock.fixed(NOW, ZoneOffset.UTC));

    private final Product keyboard =
            Product.create(ProductId.newId(), "Mechanical Keyboard", 8990);

    @BeforeEach
    void everyKeyIsNew() {
        when(idempotencyRecords.tryClaim(any())).thenReturn(true);
    }

    @Test
    void createsUnpaidOrderWithServerSidePrice() {
        when(productRepository.findById(keyboard.id()))
                .thenReturn(Optional.of(keyboard));
        when(inventoryRepository.consumeIfAvailable(keyboard.id(), 2))
                .thenReturn(true);

        CreateOrderResult result = useCase.execute(command(2));
        Order order = result.order();

        assertThat(result.outcome()).isEqualTo(CreateOrderResult.Outcome.CREATED);
        assertThat(order.customerId()).isEqualTo(CUSTOMER);
        assertThat(order.status()).isEqualTo(OrderStatus.UNPAID);
        assertThat(order.createdAt()).isEqualTo(NOW);
        assertThat(order.items()).containsExactly(
                new OrderItem(keyboard.id(), 2, 8990));
        verify(orderRepository).save(order);
    }

    @Test
    void duplicateProductLineIsRejectedBeforeAnySideEffect() {
        var line = new CreateOrderCommand.Item(keyboard.id(), 2);

        assertThatThrownBy(() -> useCase.execute(
                new CreateOrderCommand(CUSTOMER, KEY, List.of(line, line))))
                .isInstanceOf(DuplicateProductLine.class);
        verifyNoInteractions(inventoryRepository, orderRepository);
    }

    @Test
    void inactiveProductStopsTheOrderBeforeInventoryIsTouched() {
        Product mouse = Product.create(ProductId.newId(), "Mouse", 2990);
        mouse.deactivate();
        when(productRepository.findById(keyboard.id()))
                .thenReturn(Optional.of(keyboard));
        when(productRepository.findById(mouse.id()))
                .thenReturn(Optional.of(mouse));
        when(inventoryRepository.consumeIfAvailable(any(), anyInt()))
                .thenReturn(true);

        assertThatThrownBy(() -> useCase.execute(new CreateOrderCommand(
                CUSTOMER, KEY, List.of(new CreateOrderCommand.Item(keyboard.id(), 1),
                        new CreateOrderCommand.Item(mouse.id(), 1)))))
                .isInstanceOf(ProductNotOrderable.class);
        verifyNoInteractions(inventoryRepository, orderRepository);
    }

    @Test
    void insufficientInventoryIsCountedAsARejectionWithItsReason() {
        when(productRepository.findById(keyboard.id()))
                .thenReturn(Optional.of(keyboard));
        when(inventoryRepository.consumeIfAvailable(keyboard.id(), 5))
                .thenReturn(false);

        assertThatThrownBy(() -> useCase.execute(command(5)))
                .isInstanceOf(InsufficientInventory.class);

        assertThat(registry.get("order.creations")
                .tags("outcome", "rejected", "reason", "insufficient_inventory")
                .counter().count()).isEqualTo(1.0);
        assertThat(registry.find("order.creations")
                .tag("outcome", "success").counter()).isNull();
    }

    @Test
    void lostClaimReplaysStoredOrderWithoutTouchingProductsOrInventory() {
        CreateOrderCommand command = command(2);
        Order stored = Order.create(OrderId.newId(), CUSTOMER,
                List.of(new OrderItem(keyboard.id(), 2, 8990)), NOW);
        givenStoredRecord(command.items(), stored.id());
        when(orderRepository.findOwnedById(stored.id(), CUSTOMER))
                .thenReturn(Optional.of(stored));

        CreateOrderResult result = useCase.execute(command);

        assertThat(result.outcome()).isEqualTo(CreateOrderResult.Outcome.REPLAYED);
        assertThat(result.order()).isSameAs(stored);
        verifyNoInteractions(productRepository, inventoryRepository);
        verify(orderRepository, never()).save(any());
    }

    @Test
    void lostClaimWithDifferentRequestIsRejected() {
        CreateOrderCommand command = command(2);
        givenStoredRecord(command(1).items(), OrderId.newId());

        assertThatThrownBy(() -> useCase.execute(command))
                .isInstanceOf(IdempotencyKeyReused.class);
        verifyNoInteractions(productRepository, inventoryRepository);
    }

    private CreateOrderCommand command(int quantity) {
        return new CreateOrderCommand(CUSTOMER, KEY,
                List.of(new CreateOrderCommand.Item(keyboard.id(), quantity)));
    }

    private void givenStoredRecord(List<CreateOrderCommand.Item> storedItems,
            OrderId orderId) {
        when(idempotencyRecords.tryClaim(any())).thenReturn(false);
        when(idempotencyRecords.find(CUSTOMER, KEY)).thenReturn(Optional.of(
                new IdempotencyRecord(CUSTOMER, KEY,
                        RequestFingerprint.of(storedItems), orderId, NOW)));
    }
}
