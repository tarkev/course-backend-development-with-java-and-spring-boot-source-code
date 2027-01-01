package com.tarkev.ordermanagement.order.application;

import java.util.UUID;

public record IdempotencyKey(UUID value) {

    public IdempotencyKey {
        if (value == null) {
            throw new IllegalArgumentException("value is required");
        }
    }
}
