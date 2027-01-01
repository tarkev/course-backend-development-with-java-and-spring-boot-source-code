package com.tarkev.ordermanagement.order.application;

import com.tarkev.ordermanagement.payment.domain.RefundAttemptId;

public record ReconcileRefundCommand(RefundAttemptId refundAttemptId) {
}
