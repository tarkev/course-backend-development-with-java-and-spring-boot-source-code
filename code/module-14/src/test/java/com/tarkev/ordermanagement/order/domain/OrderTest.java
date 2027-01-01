package com.tarkev.ordermanagement.order.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.tarkev.ordermanagement.product.domain.ProductId;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class OrderTest {

    private static final Instant CREATED_AT =
            Instant.parse("2026-09-30T12:00:00Z");
    private static final CustomerId CUSTOMER = new CustomerId("customer-1");

    @Test
    void orderMustContainAtLeastOneItem() {
        assertThrows(IllegalArgumentException.class,
                () -> Order.create(
                        OrderId.newId(), CUSTOMER, List.of(), CREATED_AT));
    }

    @Test
    void orderCannotContainDuplicateProducts() {
        ProductId productId = ProductId.newId();
        List<OrderItem> items = List.of(
                new OrderItem(productId, 1, 1000),
                new OrderItem(productId, 2, 1000));

        assertThrows(IllegalArgumentException.class,
                () -> Order.create(
                        OrderId.newId(), CUSTOMER, items, CREATED_AT));
    }

    @Test
    void newOrderStartsUnpaid() {
        Order order = Order.create(OrderId.newId(), CUSTOMER,
                List.of(new OrderItem(ProductId.newId(), 1, 1000)),
                CREATED_AT);

        assertEquals(OrderStatus.UNPAID, order.status());
    }

    @Test
    void calculatesTotalFromOrderItems() {
        Order order = Order.create(OrderId.newId(), CUSTOMER,
                List.of(new OrderItem(ProductId.newId(), 2, 1000),
                        new OrderItem(ProductId.newId(), 1, 500)),
                CREATED_AT);

        assertEquals(2500, order.totalCents());
    }
}
