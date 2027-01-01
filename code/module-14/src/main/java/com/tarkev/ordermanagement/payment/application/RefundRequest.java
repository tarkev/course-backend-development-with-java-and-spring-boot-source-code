package com.tarkev.ordermanagement.payment.application;

import com.tarkev.ordermanagement.payment.domain.RefundAttemptId;
import java.util.Objects;

public record RefundRequest(
        RefundAttemptId refundAttemptId, String providerPaymentId, long amountCents) {

    public RefundRequest {
        Objects.requireNonNull(refundAttemptId, "refundAttemptId");
        if (providerPaymentId == null || providerPaymentId.isBlank()) {
            throw new IllegalArgumentException("providerPaymentId is required");
        }
        if (amountCents <= 0) {
            throw new IllegalArgumentException("amountCents must be positive");
        }
    }
}
