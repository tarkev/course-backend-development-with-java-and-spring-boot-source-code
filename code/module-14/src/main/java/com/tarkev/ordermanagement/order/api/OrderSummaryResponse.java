package com.tarkev.ordermanagement.order.api;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

public record OrderSummaryResponse(String id,
        @Schema(allowableValues = {"UNPAID", "PAID", "REFUNDED", "CANCELLED"})
        String status,
        Instant createdAt, long totalCents) {
}
