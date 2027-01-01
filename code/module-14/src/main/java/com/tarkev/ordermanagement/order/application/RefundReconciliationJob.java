package com.tarkev.ordermanagement.order.application;

import com.tarkev.ordermanagement.payment.application.RefundAttemptRepository;
import com.tarkev.ordermanagement.payment.domain.RefundAttempt;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnBooleanProperty("refund.reconciliation.enabled")
public class RefundReconciliationJob {

    static final Duration MINIMUM_AGE = Duration.ofMinutes(2);

    private static final Logger log =
            LoggerFactory.getLogger(RefundReconciliationJob.class);

    private final RefundAttemptRepository refundAttempts;
    private final ReconcileRefundUseCase reconcileRefund;
    private final Clock clock;

    public RefundReconciliationJob(RefundAttemptRepository refundAttempts,
            ReconcileRefundUseCase reconcileRefund, Clock clock) {
        this.refundAttempts = refundAttempts;
        this.reconcileRefund = reconcileRefund;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${refund.reconciliation.interval}")
    public void reconcileUnresolvedRefunds() {
        Instant cutoff = Instant.now(clock).minus(MINIMUM_AGE);
        for (RefundAttempt attempt :
                refundAttempts.findUnresolvedCreatedBefore(cutoff)) {
            try {
                reconcileRefund.execute(new ReconcileRefundCommand(attempt.id()));
            } catch (RuntimeException failure) {
                log.atWarn()
                        .setMessage("Refund reconciliation failed; retrying next run")
                        .addKeyValue("event.action", "refund_reconciliation_failed")
                        .addKeyValue("refundAttemptId", attempt.id().value())
                        .addKeyValue("orderId", attempt.orderId().value())
                        .addKeyValue("error.type", failure.getClass().getSimpleName())
                        .log();
            }
        }
    }
}
