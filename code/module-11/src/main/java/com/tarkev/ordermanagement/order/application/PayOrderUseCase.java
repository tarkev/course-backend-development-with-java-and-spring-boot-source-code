package com.tarkev.ordermanagement.order.application;

import com.tarkev.ordermanagement.order.domain.Order;
import com.tarkev.ordermanagement.order.domain.OrderNotPayable;
import com.tarkev.ordermanagement.order.domain.OrderStatus;
import com.tarkev.ordermanagement.payment.application.PaymentAttemptRepository;
import com.tarkev.ordermanagement.payment.application.PaymentMetrics;
import com.tarkev.ordermanagement.payment.application.PaymentOutcome;
import com.tarkev.ordermanagement.payment.application.PaymentRequest;
import com.tarkev.ordermanagement.payment.application.PaymentResult;
import com.tarkev.ordermanagement.payment.application.PaymentService;
import com.tarkev.ordermanagement.payment.domain.PaymentAttempt;
import com.tarkev.ordermanagement.payment.domain.PaymentAttemptId;
import com.tarkev.ordermanagement.payment.domain.PaymentAttemptStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.spi.LoggingEventBuilder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;

@Component
public class PayOrderUseCase {

    private static final Logger log =
            LoggerFactory.getLogger(PayOrderUseCase.class);

    private final OrderRepository orderRepository;
    private final PaymentAttemptRepository attemptRepository;
    private final PaymentService paymentService;
    private final TransactionTemplate transaction;
    private final Clock clock;
    private final PaymentMetrics paymentMetrics;

    public PayOrderUseCase(OrderRepository orderRepository,
            PaymentAttemptRepository attemptRepository,
            PaymentService paymentService, TransactionTemplate transaction,
            Clock clock, PaymentMetrics paymentMetrics) {
        this.orderRepository = orderRepository;
        this.attemptRepository = attemptRepository;
        this.paymentService = paymentService;
        this.transaction = transaction;
        this.clock = clock;
        this.paymentMetrics = paymentMetrics;
    }

    public Order execute(PayOrderCommand command) {
        // Phase 1: claim the payment in a short transaction
        PaymentAttempt attempt = transaction.execute(tx -> start(command));
        event(log.atInfo(), "Payment attempt started",
                "payment_attempt_started", attempt);

        // Phase 2: call the provider with no transaction and no lock
        PaymentResult result;
        try {
            result = paymentService.pay(
                    new PaymentRequest(attempt.orderId(), attempt.amountCents()));
        } catch (RuntimeException outcomeUnknown) {
            paymentMetrics.recordAttempt(PaymentOutcome.of(outcomeUnknown));
            transaction.executeWithoutResult(
                    tx -> recordUnknown(command, attempt.id()));
            event(log.atWarn(), "Payment outcome unknown",
                    "payment_outcome_unknown", attempt);
            throw outcomeUnknown;
        }
        paymentMetrics.recordAttempt(PaymentOutcome.of(result));

        // Phase 3: apply the confirmed result in another short transaction
        if (!result.isSuccessful()) {
            transaction.executeWithoutResult(
                    tx -> recordDeclined(command, attempt.id()));
            event(log.atInfo(), "Payment rejected by the provider",
                    "payment_rejected", attempt);
            throw new PaymentDeclined();
        }
        Order paid = transaction.execute(tx -> applySuccess(
                command, attempt.id(), result.providerPaymentId()));
        event(log.atInfo(), "Payment confirmed", "payment_confirmed", attempt);
        return paid;
    }

    private static void event(LoggingEventBuilder level, String message,
            String action, PaymentAttempt attempt) {
        level.setMessage(message)
                .addKeyValue("event.action", action)
                .addKeyValue("orderId", attempt.orderId().value())
                .addKeyValue("paymentAttemptId", attempt.id().value())
                .log();
    }

    private PaymentAttempt start(PayOrderCommand command) {
        Order order = lockOwnedOrder(command);
        if (order.status() != OrderStatus.UNPAID) {
            throw new OrderNotPayable();
        }
        if (attemptRepository.findUnresolvedByOrderId(order.id()).isPresent()) {
            throw new PaymentInProgress();
        }
        PaymentAttempt attempt = PaymentAttempt.start(PaymentAttemptId.newId(),
                order.id(), order.totalCents(), Instant.now(clock));
        attemptRepository.save(attempt);
        return attempt;
    }

    private Order applySuccess(PayOrderCommand command,
            PaymentAttemptId attemptId, String providerReference) {
        Order order = lockOwnedOrder(command);
        PaymentAttempt attempt = loadAttempt(attemptId);
        if (attempt.status() == PaymentAttemptStatus.SUCCEEDED) {
            return order; // this success was already applied
        }
        if (order.status() == OrderStatus.CANCELLED) {
            throw new IllegalStateException("Payment attempt "
                    + attemptId.value() + " succeeded for cancelled order "
                    + order.id().value());
        }
        order.markPaid();
        attempt.markSucceeded(providerReference);
        orderRepository.save(order);
        attemptRepository.save(attempt);
        return order;
    }

    private void recordDeclined(PayOrderCommand command,
            PaymentAttemptId attemptId) {
        lockOwnedOrder(command);
        PaymentAttempt attempt = loadAttempt(attemptId);
        attempt.markDeclined();
        attemptRepository.save(attempt);
    }

    private void recordUnknown(PayOrderCommand command,
            PaymentAttemptId attemptId) {
        lockOwnedOrder(command);
        PaymentAttempt attempt = loadAttempt(attemptId);
        attempt.markUnknown();
        attemptRepository.save(attempt);
    }

    private Order lockOwnedOrder(PayOrderCommand command) {
        return orderRepository
                .findOwnedForUpdate(command.orderId(), command.customerId())
                .orElseThrow(OrderNotFound::new);
    }

    private PaymentAttempt loadAttempt(PaymentAttemptId attemptId) {
        return attemptRepository.findById(attemptId).orElseThrow(
                () -> new IllegalStateException(
                        "Payment attempt " + attemptId.value() + " is missing"));
    }
}
