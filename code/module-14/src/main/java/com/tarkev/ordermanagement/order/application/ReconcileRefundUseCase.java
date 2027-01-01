package com.tarkev.ordermanagement.order.application;

import com.tarkev.ordermanagement.payment.application.*;
import com.tarkev.ordermanagement.payment.domain.PaymentAttempt;
import com.tarkev.ordermanagement.payment.domain.RefundAttempt;
import com.tarkev.ordermanagement.payment.domain.RefundAttemptId;
import com.tarkev.ordermanagement.payment.domain.RefundAttemptStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ReconcileRefundUseCase {

    private static final Logger log =
            LoggerFactory.getLogger(ReconcileRefundUseCase.class);

    private final RefundAttemptRepository refundAttempts;
    private final PaymentAttemptRepository paymentAttempts;
    private final PaymentService paymentService;
    private final RefundResultApplier results;
    private final RefundReconciliationMetrics metrics;

    public ReconcileRefundUseCase(RefundAttemptRepository refundAttempts,
            PaymentAttemptRepository paymentAttempts,
            PaymentService paymentService, RefundResultApplier results,
            RefundReconciliationMetrics metrics) {
        this.refundAttempts = refundAttempts;
        this.paymentAttempts = paymentAttempts;
        this.paymentService = paymentService;
        this.results = results;
        this.metrics = metrics;
    }

    public RefundAttempt execute(ReconcileRefundCommand command) {
        RefundAttempt attempt = load(command.refundAttemptId());
        if (!attempt.isUnresolved()) {
            return attempt; // SUCCEEDED or REJECTED: nothing left to find out
        }

        RefundLookupResult lookup;
        try {
            lookup = paymentService.lookupRefund(attempt.id());
        } catch (RuntimeException lookupFailed) {
            metrics.recordLookupFailure();
            throw lookupFailed; // we learned nothing, so nothing changes
        }
        metrics.recordLookup(lookup.status());

        switch (lookup.status()) {
            case SUCCEEDED -> results.applySuccess(
                    attempt.orderId(), attempt.id(), lookup.providerRefundId());
            case REJECTED -> results.recordRejected(attempt.orderId(), attempt.id());
            case PROCESSING -> {
                if (attempt.status() == RefundAttemptStatus.PENDING) {
                    results.recordUnknown(attempt.orderId(), attempt.id());
                }
            }
            case NOT_FOUND -> resubmit(attempt);
        }

        RefundAttempt reconciled = load(attempt.id());
        log.atInfo()
                .setMessage("Refund reconciled")
                .addKeyValue("event.action", "refund_reconciled")
                .addKeyValue("refundAttemptId", attempt.id().value())
                .addKeyValue("orderId", attempt.orderId().value())
                .addKeyValue("lookupStatus", lookup.status())
                .addKeyValue("refundAttemptStatus", reconciled.status())
                .log();
        return reconciled;
    }

    private void resubmit(RefundAttempt attempt) {
        String providerPaymentId = paymentAttempts
                .findById(attempt.paymentAttemptId())
                .map(PaymentAttempt::providerReference)
                .orElseThrow(() -> new IllegalStateException("Payment attempt "
                        + attempt.paymentAttemptId().value() + " is missing"));
        log.atInfo()
                .setMessage("Refund resubmitted after lookup found nothing")
                .addKeyValue("event.action", "refund_resubmitted")
                .addKeyValue("refundAttemptId", attempt.id().value())
                .addKeyValue("orderId", attempt.orderId().value())
                .log();

        RefundResult result;
        try {
            result = paymentService.refund(new RefundRequest(
                    attempt.id(), providerPaymentId, attempt.amountCents()));
        } catch (RuntimeException outcomeUnknown) {
            results.recordUnknown(attempt.orderId(), attempt.id());
            throw outcomeUnknown;
        }
        if (result.isSuccessful()) {
            results.applySuccess(
                    attempt.orderId(), attempt.id(), result.providerRefundId());
        } else {
            results.recordRejected(attempt.orderId(), attempt.id());
        }
    }

    private RefundAttempt load(RefundAttemptId attemptId) {
        return refundAttempts.findById(attemptId).orElseThrow(
                () -> new IllegalStateException(
                        "Refund attempt " + attemptId.value() + " is missing"));
    }
}
