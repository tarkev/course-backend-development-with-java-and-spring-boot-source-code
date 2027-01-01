package com.tarkev.ordermanagement.payment.application;

import com.tarkev.ordermanagement.order.domain.OrderId;

import java.util.Objects;

public record PaymentRequest(OrderId orderId, long amountCents) {

    public PaymentRequest {
        Objects.requireNonNull(orderId, "orderId");
        if (amountCents <= 0) {
            throw new IllegalArgumentException("amountCents must be positive");
        }
    }
}
