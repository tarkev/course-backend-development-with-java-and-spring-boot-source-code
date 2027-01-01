package com.tarkev.ordermanagement.order.application;

import com.tarkev.ordermanagement.order.domain.OrderId;
import com.tarkev.ordermanagement.payment.application.PaymentAttemptRepository;
import com.tarkev.ordermanagement.payment.domain.PaymentAttempt;
import com.tarkev.ordermanagement.payment.domain.PaymentAttemptId;
import com.tarkev.ordermanagement.payment.domain.PaymentAttemptStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

class InMemoryPaymentAttemptRepository implements PaymentAttemptRepository {

    private final List<PaymentAttempt> attempts = new ArrayList<>();

    @Override
    public void save(PaymentAttempt attempt) {
        if (!attempts.contains(attempt)) {
            attempts.add(attempt);
        }
    }

    @Override
    public Optional<PaymentAttempt> findById(PaymentAttemptId attemptId) {
        return attempts.stream()
                .filter(attempt -> attempt.id().equals(attemptId)).findFirst();
    }

    @Override
    public Optional<PaymentAttempt> findUnresolvedByOrderId(OrderId orderId) {
        return attempts.stream()
                .filter(attempt -> attempt.orderId().equals(orderId))
                .filter(PaymentAttempt::isUnresolved).findFirst();
    }

    List<PaymentAttempt> all() {
        return List.copyOf(attempts);
    }

    @Override
    public Optional<PaymentAttempt> findSucceededByOrderId(OrderId orderId) {
        return attempts.stream()
                .filter(attempt -> attempt.orderId().equals(orderId))
                .filter(attempt -> attempt.status() == PaymentAttemptStatus.SUCCEEDED)
                .findFirst();
    }
}
