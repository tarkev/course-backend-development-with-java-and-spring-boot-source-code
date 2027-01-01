package com.tarkev.ordermanagement.order.application;

import com.tarkev.ordermanagement.inventory.application.InventoryRepository;
import com.tarkev.ordermanagement.order.domain.Order;
import com.tarkev.ordermanagement.order.domain.OrderItem;
import com.tarkev.ordermanagement.payment.application.PaymentAttemptRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Component
public class CancelOrderUseCase {

    private final OrderRepository orderRepository;
    private final InventoryRepository inventoryRepository;
    private final PaymentAttemptRepository attemptRepository;

    public CancelOrderUseCase(OrderRepository orderRepository,
            InventoryRepository inventoryRepository,
            PaymentAttemptRepository attemptRepository) {
        this.orderRepository = orderRepository;
        this.inventoryRepository = inventoryRepository;
        this.attemptRepository = attemptRepository;
    }

    @Transactional
    public Order execute(CancelOrderCommand command) {
        Order order = orderRepository
                .findOwnedForUpdate(command.orderId(), command.customerId())
                .orElseThrow(OrderNotFound::new);

        if (attemptRepository.findUnresolvedByOrderId(order.id()).isPresent()) {
            throw new PaymentInProgress();
        }

        order.cancel();
        restoreInventory(order.items());
        orderRepository.save(order);

        return order;
    }

    private void restoreInventory(List<OrderItem> items) {
        List<OrderItem> sortedItems = items.stream()
                .sorted(Comparator.comparing(
                        item -> item.productId().value()))
                .toList();
        for (OrderItem item : sortedItems) {
            inventoryRepository.restore(item.productId(), item.quantity());
        }
    }
}
