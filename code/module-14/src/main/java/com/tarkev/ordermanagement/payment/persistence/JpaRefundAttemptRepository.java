package com.tarkev.ordermanagement.payment.persistence;

import com.tarkev.ordermanagement.order.domain.OrderId;
import com.tarkev.ordermanagement.payment.application.RefundAttemptRepository;
import com.tarkev.ordermanagement.payment.domain.PaymentAttemptId;
import com.tarkev.ordermanagement.payment.domain.RefundAttempt;
import com.tarkev.ordermanagement.payment.domain.RefundAttemptId;
import com.tarkev.ordermanagement.payment.domain.RefundAttemptStatus;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class JpaRefundAttemptRepository implements RefundAttemptRepository {

    private static final List<RefundAttemptStatus> UNRESOLVED =
            List.of(RefundAttemptStatus.PENDING, RefundAttemptStatus.UNKNOWN);

    private final RefundAttemptJpaRepository repository;
    private final EntityManager entityManager;

    public JpaRefundAttemptRepository(RefundAttemptJpaRepository repository,
            EntityManager entityManager) {
        this.repository = repository;
        this.entityManager = entityManager;
    }

    @Override
    public void save(RefundAttempt attempt) {
        RefundAttemptEntity existing = entityManager.find(
                RefundAttemptEntity.class, attempt.id().value());
        if (existing == null) {
            entityManager.persist(new RefundAttemptEntity(
                    attempt.id().value(), attempt.orderId().value(),
                    attempt.paymentAttemptId().value(), attempt.amountCents(),
                    attempt.status(), attempt.providerReference(),
                    attempt.createdAt()));
        } else {
            existing.resolve(attempt.status(), attempt.providerReference());
        }
    }

    @Override
    public Optional<RefundAttempt> findById(RefundAttemptId attemptId) {
        return repository.findById(attemptId.value()).map(this::toDomain);
    }

    @Override
    public Optional<RefundAttempt> findUnresolvedByOrderId(OrderId orderId) {
        return repository.findByOrderIdAndStatusIn(orderId.value(), UNRESOLVED)
                .map(this::toDomain);
    }

    private RefundAttempt toDomain(RefundAttemptEntity entity) {
        return RefundAttempt.reconstitute(
                new RefundAttemptId(entity.getId()),
                new OrderId(entity.getOrderId()),
                new PaymentAttemptId(entity.getPaymentAttemptId()),
                entity.getAmountCents(), entity.getStatus(),
                entity.getProviderReference(), entity.getCreatedAt());
    }

    @Override
    public List<RefundAttempt> findUnresolvedCreatedBefore(Instant cutoff) {
        return repository.findByStatusInAndCreatedAtBeforeOrderByCreatedAt(
                UNRESOLVED, cutoff).stream().map(this::toDomain).toList();
    }
}
