package com.tarkev.ordermanagement.order.persistence;

import com.tarkev.ordermanagement.order.domain.OrderStatus;

import java.time.Instant;
import java.util.UUID;

interface OrderSummaryRow {

    UUID getId();

    OrderStatus getStatus();

    Instant getCreatedAt();

    long getTotalCents();
}
