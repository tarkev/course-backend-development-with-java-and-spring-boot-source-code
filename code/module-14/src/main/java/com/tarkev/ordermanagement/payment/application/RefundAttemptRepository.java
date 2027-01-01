package com.tarkev.ordermanagement.payment.application;

import com.tarkev.ordermanagement.order.domain.OrderId;
import com.tarkev.ordermanagement.payment.domain.RefundAttempt;
import com.tarkev.ordermanagement.payment.domain.RefundAttemptId;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface RefundAttemptRepository {

    void save(RefundAttempt attempt);

    Optional<RefundAttempt> findById(RefundAttemptId attemptId);

    Optional<RefundAttempt> findUnresolvedByOrderId(OrderId orderId);

    List<RefundAttempt> findUnresolvedCreatedBefore(Instant cutoff);
}
