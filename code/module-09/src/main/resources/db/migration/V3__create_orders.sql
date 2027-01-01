CREATE TABLE orders (
    id UUID PRIMARY KEY,
    customer_id TEXT NOT NULL,
    status TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT orders_status_valid
        CHECK (status IN ('UNPAID', 'PAID', 'CANCELLED'))
);
