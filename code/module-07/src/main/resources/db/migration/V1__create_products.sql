CREATE TABLE products (
    id UUID PRIMARY KEY,
    name TEXT NOT NULL,
    price_cents BIGINT NOT NULL,
    active BOOLEAN NOT NULL,

    CONSTRAINT products_price_cents_non_negative
        CHECK (price_cents >= 0)
);
