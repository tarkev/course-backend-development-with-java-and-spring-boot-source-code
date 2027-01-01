package com.tarkev.ordermanagement.order.application;

import com.tarkev.ordermanagement.order.domain.Order;
import com.tarkev.ordermanagement.order.domain.OrderId;
import com.tarkev.ordermanagement.order.domain.OrderStatus;
import com.tarkev.ordermanagement.payment.application.RefundAttemptRepository;
import com.tarkev.ordermanagement.payment.domain.RefundAttempt;
import com.tarkev.ordermanagement.payment.domain.RefundAttemptId;
import com.tarkev.ordermanagement.payment.domain.RefundAttemptStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class RefundResultApplier {

    private final OrderRepository orderRepository;
    private final RefundAttemptRepository refundAttempts;
    private final TransactionTemplate transaction;

    public RefundResultApplier(OrderRepository orderRepository,
            RefundAttemptRepository refundAttempts,
            TransactionTemplate transaction) {
        this.orderRepository = orderRepository;
        this.refundAttempts = refundAttempts;
        this.transaction = transaction;
    }

    public Order applySuccess(OrderId orderId, RefundAttemptId attemptId,
            String providerRefundId) {
        return transaction.execute(tx -> {
            Order order = lockOrder(orderId);
            RefundAttempt attempt = loadAttempt(attemptId);
            if (attempt.status() == RefundAttemptStatus.SUCCEEDED) {
                return order; // this success was already applied
            }
            if (order.status() != OrderStatus.PAID) {
                throw new IllegalStateException("Refund attempt "
                        + attemptId.value() + " succeeded for "
                        + order.status() + " order " + orderId.value());
            }
            order.markRefunded();
            attempt.markSucceeded(providerRefundId); // REJECTED: IllegalStateException
            refundAttempts.save(attempt);
            orderRepository.save(order);
            return order;
        });
    }

    public void recordRejected(OrderId orderId, RefundAttemptId attemptId) {
        transaction.executeWithoutResult(tx -> {
            lockOrder(orderId);
            RefundAttempt attempt = loadAttempt(attemptId);
            if (attempt.status() != RefundAttemptStatus.REJECTED) {
                attempt.markRejected(); // SUCCEEDED: IllegalStateException
                refundAttempts.save(attempt);
            }
        });
    }

    public void recordUnknown(OrderId orderId, RefundAttemptId attemptId) {
        transaction.executeWithoutResult(tx -> {
            lockOrder(orderId);
            RefundAttempt attempt = loadAttempt(attemptId);
            if (attempt.isUnresolved()) { // a confirmed outcome is never downgraded
                attempt.markUnknown();
                refundAttempts.save(attempt);
            }
        });
    }

    private Order lockOrder(OrderId orderId) {
        return orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(OrderNotFound::new);
    }

    private RefundAttempt loadAttempt(RefundAttemptId attemptId) {
        return refundAttempts.findById(attemptId).orElseThrow(
                () -> new IllegalStateException(
                        "Refund attempt " + attemptId.value() + " is missing"));
    }
}
