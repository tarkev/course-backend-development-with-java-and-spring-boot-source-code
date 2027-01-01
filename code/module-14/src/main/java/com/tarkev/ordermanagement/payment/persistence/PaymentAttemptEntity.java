package com.tarkev.ordermanagement.payment.persistence;

import com.tarkev.ordermanagement.payment.domain.PaymentAttemptStatus;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payment_attempts")
public class PaymentAttemptEntity {

    @Id
    private UUID id;

    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    @Column(name = "amount_cents", nullable = false)
    private long amountCents;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private PaymentAttemptStatus status;

    @Column(name = "provider_reference")
    private String providerReference;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected PaymentAttemptEntity() {
    }

    public PaymentAttemptEntity(UUID id, UUID orderId, long amountCents,
            PaymentAttemptStatus status, String providerReference,
            Instant createdAt) {
        this.id = id;
        this.orderId = orderId;
        this.amountCents = amountCents;
        this.status = status;
        this.providerReference = providerReference;
        this.createdAt = createdAt;
    }

    public void resolve(PaymentAttemptStatus status, String providerReference) {
        this.status = status;
        this.providerReference = providerReference;
    }

    public UUID getId() { return id; }

    public UUID getOrderId() { return orderId; }

    public long getAmountCents() { return amountCents; }

    public PaymentAttemptStatus getStatus() { return status; }

    public String getProviderReference() { return providerReference; }

    public Instant getCreatedAt() { return createdAt; }
}
