package com.tarkev.ordermanagement.order.application;

import com.tarkev.ordermanagement.order.domain.OrderId;

public record RefundOrderCommand(OrderId orderId) {
}
