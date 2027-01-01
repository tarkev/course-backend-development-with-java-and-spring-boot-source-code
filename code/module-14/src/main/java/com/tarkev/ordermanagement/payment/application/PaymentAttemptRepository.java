package com.tarkev.ordermanagement.payment.application;

import com.tarkev.ordermanagement.order.domain.OrderId;
import com.tarkev.ordermanagement.payment.domain.PaymentAttempt;
import com.tarkev.ordermanagement.payment.domain.PaymentAttemptId;

import java.util.Optional;

public interface PaymentAttemptRepository {

    void save(PaymentAttempt attempt);

    Optional<PaymentAttempt> findById(PaymentAttemptId attemptId);

    Optional<PaymentAttempt> findUnresolvedByOrderId(OrderId orderId);

    Optional<PaymentAttempt> findSucceededByOrderId(OrderId orderId);
}
