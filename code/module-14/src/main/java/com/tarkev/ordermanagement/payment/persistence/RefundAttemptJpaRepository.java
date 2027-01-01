package com.tarkev.ordermanagement.payment.persistence;

import com.tarkev.ordermanagement.payment.domain.RefundAttemptStatus;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

interface RefundAttemptJpaRepository
        extends JpaRepository<RefundAttemptEntity, UUID> {

    Optional<RefundAttemptEntity> findByOrderIdAndStatusIn(
            UUID orderId, Collection<RefundAttemptStatus> statuses);

    List<RefundAttemptEntity> findByStatusInAndCreatedAtBeforeOrderByCreatedAt(
            Collection<RefundAttemptStatus> statuses, Instant cutoff);
}
