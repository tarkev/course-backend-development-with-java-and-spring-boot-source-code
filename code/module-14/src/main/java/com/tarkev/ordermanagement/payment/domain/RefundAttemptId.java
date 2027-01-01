package com.tarkev.ordermanagement.payment.domain;

import java.util.Objects;
import java.util.UUID;

public record RefundAttemptId(UUID value) {

    public RefundAttemptId {
        Objects.requireNonNull(value, "Refund attempt ID is required.");
    }

    public static RefundAttemptId newId() {
        return new RefundAttemptId(UUID.randomUUID());
    }
}
