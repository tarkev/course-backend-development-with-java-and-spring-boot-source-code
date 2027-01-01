package com.tarkev.ordermanagement.order.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.tarkev.ordermanagement.product.domain.ProductId;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class OrderLifecycleTest {

    private static final Instant CREATED_AT =
            Instant.parse("2026-09-30T12:00:00Z");
    private static final CustomerId CUSTOMER = new CustomerId("customer-1");
    private static final List<OrderItem> ITEMS =
            List.of(new OrderItem(ProductId.newId(), 2, 1500));

    private Order createOrder() {
        return Order.create(OrderId.newId(), CUSTOMER, ITEMS, CREATED_AT);
    }

    @Test
    void newOrderStartsUnpaid() {
        assertEquals(OrderStatus.UNPAID, createOrder().status());
    }

    @Test
    void unpaidOrderCanBeMarkedPaid() {
        Order order = createOrder();
        order.markPaid();
        assertEquals(OrderStatus.PAID, order.status());
    }

    @Test
    void unpaidOrderCanBeCancelled() {
        Order order = createOrder();
        order.cancel();
        assertEquals(OrderStatus.CANCELLED, order.status());
    }

    @Test
    void paidOrderCannotBeCancelled() {
        Order order = createOrder();
        order.markPaid();
        assertThrows(OrderNotCancellable.class, order::cancel);
        assertEquals(OrderStatus.PAID, order.status());
    }

    @Test
    void cancelledOrderCannotBeMarkedPaid() {
        Order order = createOrder();
        order.cancel();
        assertThrows(OrderNotPayable.class, order::markPaid);
        assertEquals(OrderStatus.CANCELLED, order.status());
    }

    @Test
    void paidOrderCannotBeMarkedPaidAgain() {
        Order order = createOrder();
        order.markPaid();
        assertThrows(OrderNotPayable.class, order::markPaid);
    }

    @Test
    void cancelledOrderCannotBeCancelledAgain() {
        Order order = createOrder();
        order.cancel();
        assertThrows(OrderNotCancellable.class, order::cancel);
    }

    @Test
    void reconstitutionPreservesStoredStatus() {
        Order order = Order.reconstitute(OrderId.newId(), CUSTOMER, ITEMS,
                OrderStatus.PAID, CREATED_AT);
        assertEquals(OrderStatus.PAID, order.status());
    }
}
