package com.tarkev.ordermanagement.order;

import com.tarkev.ordermanagement.order.domain.CustomerId;
import com.tarkev.ordermanagement.order.domain.Order;
import com.tarkev.ordermanagement.order.domain.OrderId;
import com.tarkev.ordermanagement.order.domain.OrderItem;
import com.tarkev.ordermanagement.product.domain.ProductId;

import java.time.Instant;
import java.util.List;

public final class OrderFixtures {

    public static final Instant CREATED_AT =
            Instant.parse("2026-10-04T12:00:00Z");

    private OrderFixtures() {
    }

    public static OrderItem item(
            ProductId productId, int quantity, long unitPriceCents) {
        return new OrderItem(productId, quantity, unitPriceCents);
    }

    public static Order unpaidOrder(CustomerId owner, OrderItem... items) {
        return Order.create(OrderId.newId(), owner, List.of(items), CREATED_AT);
    }

    public static Order cancelledOrder(CustomerId owner, OrderItem... items) {
        Order order = unpaidOrder(owner, items);
        order.cancel();
        return order;
    }
}
