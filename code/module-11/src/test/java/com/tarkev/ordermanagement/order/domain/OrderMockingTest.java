package com.tarkev.ordermanagement.order.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.tarkev.ordermanagement.product.domain.ProductId;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class OrderMockingTest {

    @Test
    void mockedPaidOrderCanBeCancelled() {
        Order order = mock(Order.class);
        when(order.status()).thenReturn(OrderStatus.PAID);

        order.cancel(); // a mock has no lifecycle rules: nothing happens

        assertEquals(OrderStatus.PAID, order.status());
    }

    @Test
    void realPaidOrderCannotBeCancelled() {
        Order order = Order.create(OrderId.newId(),
                new CustomerId("customer-a"),
                List.of(new OrderItem(ProductId.newId(), 2, 8990L)),
                Instant.parse("2026-10-04T12:00:00Z"));
        order.markPaid();

        assertThrows(OrderNotCancellable.class, order::cancel);
    }
}
