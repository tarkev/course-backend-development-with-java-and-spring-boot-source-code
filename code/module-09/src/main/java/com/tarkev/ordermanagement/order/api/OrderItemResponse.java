package com.tarkev.ordermanagement.order.api;

import com.tarkev.ordermanagement.order.domain.OrderItem;

public record OrderItemResponse(String productId, int quantity,
        long unitPriceCents, long totalCents) {

    public static OrderItemResponse from(OrderItem item) {
        return new OrderItemResponse(item.productId().value().toString(),
                item.quantity(), item.unitPriceCents(), item.totalCents());
    }
}
