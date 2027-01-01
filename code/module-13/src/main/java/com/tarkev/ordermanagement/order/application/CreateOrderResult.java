package com.tarkev.ordermanagement.order.application;

import com.tarkev.ordermanagement.order.domain.Order;

public record CreateOrderResult(Order order, Outcome outcome) {

    public enum Outcome {
        CREATED,
        REPLAYED
    }
}
