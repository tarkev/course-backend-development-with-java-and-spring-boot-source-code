package com.tarkev.ordermanagement.order.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.tarkev.ordermanagement.product.domain.ProductId;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class OrderRefundTest {

    private static Order order(OrderStatus status) {
        return Order.reconstitute(OrderId.newId(), new CustomerId("customer-1"),
                List.of(new OrderItem(ProductId.newId(), 2, 1500)), status,
                Instant.parse("2026-09-30T12:00:00Z"));
    }

    @Test
    void paidOrderCanBeMarkedRefunded() {
        Order order = order(OrderStatus.PAID);
        order.markRefunded();
        assertEquals(OrderStatus.REFUNDED, order.status());
    }

    @Test
    void onlyPaidOrdersCanBeRefunded() {
        for (OrderStatus status : List.of(OrderStatus.UNPAID,
                OrderStatus.CANCELLED, OrderStatus.REFUNDED)) {
            Order order = order(status);
            assertThrows(OrderNotRefundable.class, order::markRefunded);
            assertEquals(status, order.status());
        }
    }
}
