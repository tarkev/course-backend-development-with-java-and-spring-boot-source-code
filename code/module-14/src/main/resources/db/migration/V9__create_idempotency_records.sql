-- V9__create_idempotency_records.sql
CREATE TABLE idempotency_records (
    customer_id TEXT NOT NULL,
    idempotency_key UUID NOT NULL,
    request_fingerprint TEXT NOT NULL,
    order_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT idempotency_records_pk
        PRIMARY KEY (customer_id, idempotency_key),

    CONSTRAINT idempotency_records_order_unique
        UNIQUE (order_id),

    CONSTRAINT idempotency_records_order_fk
        FOREIGN KEY (order_id)
        REFERENCES orders(id)
        DEFERRABLE INITIALLY DEFERRED,

    CONSTRAINT idempotency_records_fingerprint_sha256
        CHECK (request_fingerprint ~ '^[0-9a-f]{64}$')
);
