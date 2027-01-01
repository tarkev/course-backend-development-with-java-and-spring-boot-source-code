package com.tarkev.ordermanagement.order.api;

import com.tarkev.ordermanagement.order.domain.Order;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;

public record OrderResponse(String id,
        @Schema(allowableValues = {"UNPAID", "PAID", "REFUNDED", "CANCELLED"})
        String status,
        Instant createdAt, List<OrderItemResponse> items, long totalCents) {

    public static OrderResponse from(Order order) {
        List<OrderItemResponse> items =
                order.items().stream().map(OrderItemResponse::from).toList();
        return new OrderResponse(order.id().value().toString(),
                order.status().name(), order.createdAt(), items,
                order.totalCents());
    }
}
