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
import org.junit.jupiter.api.Test;

class CreateOrderUseCaseTest {

    private static final Instant NOW = Instant.parse("2026-10-04T12:00:00Z");
    private static final CustomerId CUSTOMER = new CustomerId("customer-123");

    private final ProductRepository productRepository =
            mock(ProductRepository.class);
    private final InventoryRepository inventoryRepository =
            mock(InventoryRepository.class);
    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final CreateOrderUseCase useCase = new CreateOrderUseCase(
            productRepository, inventoryRepository, orderRepository,
            Clock.fixed(NOW, ZoneOffset.UTC), new OrderMetrics(registry));

    private final Product keyboard =
            Product.create(ProductId.newId(), "Mechanical Keyboard", 8990);

    @Test
    void createsUnpaidOrderWithServerSidePrice() {
        when(productRepository.findById(keyboard.id()))
                .thenReturn(Optional.of(keyboard));
        when(inventoryRepository.consumeIfAvailable(keyboard.id(), 2))
                .thenReturn(true);

        Order order = useCase.execute(new CreateOrderCommand(CUSTOMER,
                List.of(new CreateOrderCommand.Item(keyboard.id(), 2))));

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
                new CreateOrderCommand(CUSTOMER, List.of(line, line))))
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
                CUSTOMER, List.of(new CreateOrderCommand.Item(keyboard.id(), 1),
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

        assertThatThrownBy(() -> useCase.execute(new CreateOrderCommand(
                CUSTOMER, List.of(new CreateOrderCommand.Item(keyboard.id(), 5)))))
                .isInstanceOf(InsufficientInventory.class);

        assertThat(registry.get("order.creations")
                .tags("outcome", "rejected", "reason", "insufficient_inventory")
                .counter().count()).isEqualTo(1.0);
        assertThat(registry.find("order.creations")
                .tag("outcome", "success").counter()).isNull();
    }
}
