package com.tarkev.ordermanagement.order.application;

import com.tarkev.ordermanagement.order.domain.CustomerId;
import com.tarkev.ordermanagement.order.domain.OrderId;
import java.time.Instant;

public record IdempotencyRecord(CustomerId customerId, IdempotencyKey key,
        RequestFingerprint fingerprint, OrderId orderId, Instant createdAt) {
}
