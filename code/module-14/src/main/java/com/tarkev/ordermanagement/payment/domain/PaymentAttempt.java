package com.tarkev.ordermanagement.payment.domain;

import com.tarkev.ordermanagement.order.domain.OrderId;

import java.time.Instant;
import java.util.Objects;

public final class PaymentAttempt {

    private final PaymentAttemptId id;
    private final OrderId orderId;
    private final long amountCents;
    private final Instant createdAt;
    private PaymentAttemptStatus status;
    private String providerReference;

    private PaymentAttempt(PaymentAttemptId id, OrderId orderId,
            long amountCents, PaymentAttemptStatus status,
            String providerReference, Instant createdAt) {
        if (amountCents < 0) {
            throw new IllegalArgumentException("Amount cannot be negative.");
        }
        this.id = Objects.requireNonNull(id, "Attempt ID is required.");
        this.orderId = Objects.requireNonNull(orderId, "Order ID is required.");
        this.amountCents = amountCents;
        this.status = Objects.requireNonNull(status, "Status is required.");
        this.providerReference = providerReference;
        this.createdAt = Objects.requireNonNull(createdAt, "Time is required.");
    }

    public static PaymentAttempt start(PaymentAttemptId id, OrderId orderId,
            long amountCents, Instant createdAt) {
        return new PaymentAttempt(id, orderId, amountCents,
                PaymentAttemptStatus.PENDING, null, createdAt);
    }

    public static PaymentAttempt reconstitute(PaymentAttemptId id,
            OrderId orderId, long amountCents, PaymentAttemptStatus status,
            String providerReference, Instant createdAt) {
        return new PaymentAttempt(id, orderId, amountCents, status,
                providerReference, createdAt);
    }

    public boolean isUnresolved() {
        return status == PaymentAttemptStatus.PENDING
                || status == PaymentAttemptStatus.UNKNOWN;
    }

    public void markSucceeded(String providerReference) {
        requireUnresolved();
        this.providerReference = Objects.requireNonNull(
                providerReference, "Provider reference is required.");
        status = PaymentAttemptStatus.SUCCEEDED;
    }

    public void markDeclined() {
        requireUnresolved();
        status = PaymentAttemptStatus.DECLINED;
    }

    public void markUnknown() {
        requireUnresolved();
        status = PaymentAttemptStatus.UNKNOWN;
    }

    private void requireUnresolved() {
        if (!isUnresolved()) {
            throw new IllegalStateException(
                    "Payment attempt " + id.value() + " is already " + status);
        }
    }

    public PaymentAttemptId id() { return id; }

    public OrderId orderId() { return orderId; }

    public long amountCents() { return amountCents; }

    public PaymentAttemptStatus status() { return status; }

    public String providerReference() { return providerReference; }

    public Instant createdAt() { return createdAt; }
}
