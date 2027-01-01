-- V10__add_refunds.sql
SET LOCAL lock_timeout = '2s';

CREATE TABLE refund_attempts (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL,
    payment_attempt_id UUID NOT NULL,
    amount_cents BIGINT NOT NULL,
    status TEXT NOT NULL,
    provider_reference TEXT,
    created_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT refund_attempts_order_fk
        FOREIGN KEY (order_id)
        REFERENCES orders(id),

    CONSTRAINT refund_attempts_payment_attempt_fk
        FOREIGN KEY (payment_attempt_id)
        REFERENCES payment_attempts(id),

    CONSTRAINT refund_attempts_amount_cents_non_negative
        CHECK (amount_cents >= 0),

    CONSTRAINT refund_attempts_status_valid
        CHECK (status IN ('PENDING', 'UNKNOWN', 'SUCCEEDED', 'REJECTED')),

    CONSTRAINT refund_attempts_success_has_reference
        CHECK (status <> 'SUCCEEDED' OR provider_reference IS NOT NULL),

    CONSTRAINT refund_attempts_provider_reference_unique
        UNIQUE (provider_reference)
);

CREATE UNIQUE INDEX refund_attempts_one_live_per_order
    ON refund_attempts (order_id)
    WHERE status IN ('PENDING', 'UNKNOWN', 'SUCCEEDED');

ALTER TABLE orders
    DROP CONSTRAINT orders_status_valid,
    ADD CONSTRAINT orders_status_valid
        CHECK (status IN ('UNPAID', 'PAID', 'REFUNDED', 'CANCELLED'));
