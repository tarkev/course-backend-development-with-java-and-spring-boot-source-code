package com.tarkev.ordermanagement.order.application;

import com.tarkev.ordermanagement.order.domain.Order;
import com.tarkev.ordermanagement.order.domain.OrderId;
import com.tarkev.ordermanagement.order.domain.OrderNotRefundable;
import com.tarkev.ordermanagement.order.domain.OrderStatus;
import com.tarkev.ordermanagement.payment.application.PaymentAttemptRepository;
import com.tarkev.ordermanagement.payment.application.PaymentService;
import com.tarkev.ordermanagement.payment.application.RefundAttemptRepository;
import com.tarkev.ordermanagement.payment.application.RefundRequest;
import com.tarkev.ordermanagement.payment.application.RefundResult;
import com.tarkev.ordermanagement.payment.domain.PaymentAttempt;
import com.tarkev.ordermanagement.payment.domain.RefundAttempt;
import com.tarkev.ordermanagement.payment.domain.RefundAttemptId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.spi.LoggingEventBuilder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;

@Component
public class RefundOrderUseCase {

    private static final Logger log =
            LoggerFactory.getLogger(RefundOrderUseCase.class);

    private final OrderRepository orderRepository;
    private final PaymentAttemptRepository paymentAttemptRepository;
    private final RefundAttemptRepository refundAttemptRepository;
    private final PaymentService paymentService;
    private final RefundResultApplier results;
    private final TransactionTemplate transaction;
    private final Clock clock;

    public RefundOrderUseCase(OrderRepository orderRepository,
            PaymentAttemptRepository paymentAttemptRepository,
            RefundAttemptRepository refundAttemptRepository,
            PaymentService paymentService, RefundResultApplier results,
            TransactionTemplate transaction, Clock clock) {
        this.orderRepository = orderRepository;
        this.paymentAttemptRepository = paymentAttemptRepository;
        this.refundAttemptRepository = refundAttemptRepository;
        this.paymentService = paymentService;
        this.results = results;
        this.transaction = transaction;
        this.clock = clock;
    }

    public Order execute(RefundOrderCommand command) {
        // Phase 1: claim the refund in a short transaction
        RefundRequest request = transaction.execute(tx -> start(command));
        event(log.atInfo(), "Refund attempt started", "refund_attempt_started",
                command.orderId(), request.refundAttemptId());

        // Phase 2: call the provider with no transaction and no lock
        RefundResult result;
        try {
            result = paymentService.refund(request);
        } catch (RuntimeException outcomeUnknown) {
            results.recordUnknown(command.orderId(), request.refundAttemptId());
            event(log.atWarn(), "Refund outcome unknown",
                    "refund_outcome_unknown",
                    command.orderId(), request.refundAttemptId());
            throw outcomeUnknown;
        }

        // Phase 3: apply the confirmed result through the shared applier
        if (!result.isSuccessful()) {
            results.recordRejected(command.orderId(), request.refundAttemptId());
            event(log.atInfo().addKeyValue("reason", result.rejectionReason()),
                    "Refund rejected by the provider", "refund_rejected",
                    command.orderId(), request.refundAttemptId());
            throw new RefundRejected();
        }
        Order refunded = results.applySuccess(command.orderId(),
                request.refundAttemptId(), result.providerRefundId());
        event(log.atInfo(), "Refund confirmed", "refund_confirmed",
                command.orderId(), request.refundAttemptId());
        return refunded;
    }

    private RefundRequest start(RefundOrderCommand command) {
        Order order = orderRepository.findByIdForUpdate(command.orderId())
                .orElseThrow(OrderNotFound::new);
        if (order.status() != OrderStatus.PAID) {
            throw new OrderNotRefundable();
        }
        if (refundAttemptRepository.findUnresolvedByOrderId(order.id())
                .isPresent()) {
            throw new RefundInProgress();
        }
        PaymentAttempt payment = paymentAttemptRepository
                .findSucceededByOrderId(order.id())
                .orElseThrow(() -> new IllegalStateException("Paid order "
                        + order.id().value() + " has no succeeded payment"));
        RefundAttempt attempt = RefundAttempt.start(RefundAttemptId.newId(),
                order.id(), payment.id(), payment.amountCents(),
                Instant.now(clock));
        refundAttemptRepository.save(attempt);
        return new RefundRequest(attempt.id(), payment.providerReference(),
                attempt.amountCents());
    }

    private static void event(LoggingEventBuilder level, String message,
            String action, OrderId orderId, RefundAttemptId attemptId) {
        level.setMessage(message)
                .addKeyValue("event.action", action)
                .addKeyValue("orderId", orderId.value())
                .addKeyValue("refundAttemptId", attemptId.value())
                .log();
    }
}
