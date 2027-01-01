package com.tarkev.ordermanagement.payment.domain;

import com.tarkev.ordermanagement.order.domain.OrderId;

import java.time.Instant;
import java.util.Objects;

public final class RefundAttempt {

    private final RefundAttemptId id;
    private final OrderId orderId;
    private final PaymentAttemptId paymentAttemptId;
    private final long amountCents;
    private final Instant createdAt;
    private RefundAttemptStatus status;
    private String providerReference;

    private RefundAttempt(RefundAttemptId id, OrderId orderId,
            PaymentAttemptId paymentAttemptId, long amountCents,
            RefundAttemptStatus status, String providerReference,
            Instant createdAt) {
        if (amountCents < 0) {
            throw new IllegalArgumentException("Amount cannot be negative.");
        }
        this.id = Objects.requireNonNull(id, "Attempt ID is required.");
        this.orderId = Objects.requireNonNull(orderId, "Order ID is required.");
        this.paymentAttemptId = Objects.requireNonNull(
                paymentAttemptId, "Payment attempt ID is required.");
        this.amountCents = amountCents;
        this.status = Objects.requireNonNull(status, "Status is required.");
        if (status == RefundAttemptStatus.SUCCEEDED
                && providerReference == null) {
            throw new IllegalArgumentException(
                    "A succeeded refund needs a provider reference.");
        }
        this.providerReference = providerReference;
        this.createdAt = Objects.requireNonNull(createdAt, "Time is required.");
    }

    public static RefundAttempt start(RefundAttemptId id, OrderId orderId,
            PaymentAttemptId paymentAttemptId, long amountCents,
            Instant createdAt) {
        return new RefundAttempt(id, orderId, paymentAttemptId, amountCents,
                RefundAttemptStatus.PENDING, null, createdAt);
    }

    public static RefundAttempt reconstitute(RefundAttemptId id,
            OrderId orderId, PaymentAttemptId paymentAttemptId,
            long amountCents, RefundAttemptStatus status,
            String providerReference, Instant createdAt) {
        return new RefundAttempt(id, orderId, paymentAttemptId, amountCents,
                status, providerReference, createdAt);
    }

    public boolean isUnresolved() {
        return status == RefundAttemptStatus.PENDING
                || status == RefundAttemptStatus.UNKNOWN;
    }

    public void markSucceeded(String providerReference) {
        requireUnresolved();
        this.providerReference = Objects.requireNonNull(
                providerReference, "Provider reference is required.");
        status = RefundAttemptStatus.SUCCEEDED;
    }

    public void markRejected() {
        requireUnresolved();
        status = RefundAttemptStatus.REJECTED;
    }

    public void markUnknown() {
        requireUnresolved();
        status = RefundAttemptStatus.UNKNOWN;
    }

    private void requireUnresolved() {
        if (!isUnresolved()) {
            throw new IllegalStateException(
                    "Refund attempt " + id.value() + " is already " + status);
        }
    }

    public RefundAttemptId id() { return id; }

    public OrderId orderId() { return orderId; }

    public PaymentAttemptId paymentAttemptId() { return paymentAttemptId; }

    public long amountCents() { return amountCents; }

    public RefundAttemptStatus status() { return status; }

    public String providerReference() { return providerReference; }

    public Instant createdAt() { return createdAt; }
}
