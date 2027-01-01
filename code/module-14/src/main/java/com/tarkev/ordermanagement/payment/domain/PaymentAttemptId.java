package com.tarkev.ordermanagement.payment.domain;

import java.util.Objects;
import java.util.UUID;

public record PaymentAttemptId(UUID value) {

    public PaymentAttemptId {
        Objects.requireNonNull(value, "Payment attempt ID is required.");
    }

    public static PaymentAttemptId newId() {
        return new PaymentAttemptId(UUID.randomUUID());
    }
}
