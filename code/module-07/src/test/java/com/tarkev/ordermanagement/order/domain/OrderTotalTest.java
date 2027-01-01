package com.tarkev.ordermanagement.order.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.tarkev.ordermanagement.product.domain.ProductId;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class OrderTotalTest {

    private static final Instant CREATED_AT =
            Instant.parse("2026-10-02T18:30:00Z");

    @Test
    void totalIsTheSumOfLineTotals() {
        OrderItem keyboard = new OrderItem(ProductId.newId(), 2, 8990);
        OrderItem dock = new OrderItem(ProductId.newId(), 1, 6950);

        Order order = orderOf(keyboard, dock);

        assertEquals(17980L, keyboard.totalCents());
        assertEquals(6950L, dock.totalCents());
        assertEquals(24930L, order.totalCents());
    }

    @Test
    void zeroPricedItemIsValid() {
        OrderItem sample = new OrderItem(ProductId.newId(), 5, 0);

        assertEquals(0L, orderOf(sample).totalCents());
    }

    @Test
    void unrepresentableLineTotalFails() {
        OrderItem huge = new OrderItem(ProductId.newId(), 2, Long.MAX_VALUE);

        assertThrows(ArithmeticException.class, huge::totalCents);
    }

    private static Order orderOf(OrderItem... items) {
        return Order.create(OrderId.newId(), new CustomerId("customer-123"),
                List.of(items), CREATED_AT);
    }
}
