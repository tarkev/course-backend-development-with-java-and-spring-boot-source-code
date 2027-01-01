package com.tarkev.ordermanagement.payment.persistence;

import com.tarkev.ordermanagement.payment.domain.PaymentAttemptStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

interface PaymentAttemptJpaRepository
        extends JpaRepository<PaymentAttemptEntity, UUID> {

    Optional<PaymentAttemptEntity> findByOrderIdAndStatusIn(
            UUID orderId, Collection<PaymentAttemptStatus> statuses);

    Optional<PaymentAttemptEntity> findByOrderIdAndStatus(
            UUID orderId, PaymentAttemptStatus status);
}
