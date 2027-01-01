package com.tarkev.ordermanagement.order.application;

import com.tarkev.ordermanagement.order.domain.OrderId;
import com.tarkev.ordermanagement.order.domain.OrderStatus;

import java.time.Instant;

public record OrderSummary(
        OrderId id, OrderStatus status, Instant createdAt, long totalCents) {
}
