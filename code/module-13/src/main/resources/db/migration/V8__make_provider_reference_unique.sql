-- V8__make_provider_reference_unique.sql
CREATE UNIQUE INDEX payment_attempts_provider_reference_unique
    ON payment_attempts (provider_reference);
