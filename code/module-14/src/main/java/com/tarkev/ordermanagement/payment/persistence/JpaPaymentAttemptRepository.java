package com.tarkev.ordermanagement.payment.persistence;

import com.tarkev.ordermanagement.order.domain.OrderId;
import com.tarkev.ordermanagement.payment.application.PaymentAttemptRepository;
import com.tarkev.ordermanagement.payment.domain.PaymentAttempt;
import com.tarkev.ordermanagement.payment.domain.PaymentAttemptId;
import com.tarkev.ordermanagement.payment.domain.PaymentAttemptStatus;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class JpaPaymentAttemptRepository implements PaymentAttemptRepository {

    private static final List<PaymentAttemptStatus> UNRESOLVED =
            List.of(PaymentAttemptStatus.PENDING, PaymentAttemptStatus.UNKNOWN);

    private final PaymentAttemptJpaRepository repository;
    private final EntityManager entityManager;

    public JpaPaymentAttemptRepository(PaymentAttemptJpaRepository repository,
            EntityManager entityManager) {
        this.repository = repository;
        this.entityManager = entityManager;
    }

    @Override
    public void save(PaymentAttempt attempt) {
        PaymentAttemptEntity existing = entityManager.find(
                PaymentAttemptEntity.class, attempt.id().value());
        if (existing == null) {
            entityManager.persist(new PaymentAttemptEntity(
                    attempt.id().value(), attempt.orderId().value(),
                    attempt.amountCents(), attempt.status(),
                    attempt.providerReference(), attempt.createdAt()));
        } else {
            existing.resolve(attempt.status(), attempt.providerReference());
        }
    }

    @Override
    public Optional<PaymentAttempt> findById(PaymentAttemptId attemptId) {
        return repository.findById(attemptId.value()).map(this::toDomain);
    }

    @Override
    public Optional<PaymentAttempt> findUnresolvedByOrderId(OrderId orderId) {
        return repository.findByOrderIdAndStatusIn(orderId.value(), UNRESOLVED)
                .map(this::toDomain);
    }

    private PaymentAttempt toDomain(PaymentAttemptEntity entity) {
        return PaymentAttempt.reconstitute(
                new PaymentAttemptId(entity.getId()),
                new OrderId(entity.getOrderId()), entity.getAmountCents(),
                entity.getStatus(), entity.getProviderReference(),
                entity.getCreatedAt());
    }

    @Override
    public Optional<PaymentAttempt> findSucceededByOrderId(OrderId orderId) {
        return repository.findByOrderIdAndStatus(
                orderId.value(), PaymentAttemptStatus.SUCCEEDED).map(this::toDomain);
    }
}
