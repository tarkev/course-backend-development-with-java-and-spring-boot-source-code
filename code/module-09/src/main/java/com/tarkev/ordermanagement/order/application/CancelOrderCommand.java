package com.tarkev.ordermanagement.order.application;

import com.tarkev.ordermanagement.order.domain.CustomerId;
import com.tarkev.ordermanagement.order.domain.OrderId;

public record CancelOrderCommand(CustomerId customerId, OrderId orderId) {
}
