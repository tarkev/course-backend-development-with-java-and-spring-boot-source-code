package com.tarkev.ordermanagement.payment.persistence;

import com.tarkev.ordermanagement.payment.domain.RefundAttemptStatus;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "refund_attempts")
public class RefundAttemptEntity {

    @Id
    private UUID id;

    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    @Column(name = "payment_attempt_id", nullable = false)
    private UUID paymentAttemptId;

    @Column(name = "amount_cents", nullable = false)
    private long amountCents;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private RefundAttemptStatus status;

    @Column(name = "provider_reference")
    private String providerReference;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected RefundAttemptEntity() {
    }

    public RefundAttemptEntity(UUID id, UUID orderId, UUID paymentAttemptId,
            long amountCents, RefundAttemptStatus status,
            String providerReference, Instant createdAt) {
        this.id = id;
        this.orderId = orderId;
        this.paymentAttemptId = paymentAttemptId;
        this.amountCents = amountCents;
        this.status = status;
        this.providerReference = providerReference;
        this.createdAt = createdAt;
    }

    public void resolve(RefundAttemptStatus status, String providerReference) {
        this.status = status;
        this.providerReference = providerReference;
    }

    public UUID getId() { return id; }

    public UUID getOrderId() { return orderId; }

    public UUID getPaymentAttemptId() { return paymentAttemptId; }

    public long getAmountCents() { return amountCents; }

    public RefundAttemptStatus getStatus() { return status; }

    public String getProviderReference() { return providerReference; }

    public Instant getCreatedAt() { return createdAt; }
}
