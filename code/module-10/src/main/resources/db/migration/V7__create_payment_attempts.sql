-- V7__create_payment_attempts.sql
CREATE TABLE payment_attempts (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL,
    amount_cents BIGINT NOT NULL,
    status TEXT NOT NULL,
    provider_reference TEXT,
    created_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT payment_attempts_order_fk
        FOREIGN KEY (order_id)
        REFERENCES orders(id),

    CONSTRAINT payment_attempts_amount_cents_non_negative
        CHECK (amount_cents >= 0),

    CONSTRAINT payment_attempts_status_valid
        CHECK (status IN ('PENDING', 'UNKNOWN', 'SUCCEEDED', 'DECLINED')),

    CONSTRAINT payment_attempts_success_has_reference
        CHECK (status <> 'SUCCEEDED' OR provider_reference IS NOT NULL)
);

CREATE UNIQUE INDEX payment_attempts_one_live_per_order
    ON payment_attempts (order_id)
    WHERE status IN ('PENDING', 'UNKNOWN', 'SUCCEEDED');
