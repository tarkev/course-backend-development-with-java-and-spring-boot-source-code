package com.tarkev.ordermanagement.order.application;

import com.tarkev.ordermanagement.order.domain.CustomerId;
import java.util.Optional;

public interface IdempotencyRecordRepository {

    boolean tryClaim(IdempotencyRecord record);

    Optional<IdempotencyRecord> find(CustomerId customerId, IdempotencyKey key);
}
