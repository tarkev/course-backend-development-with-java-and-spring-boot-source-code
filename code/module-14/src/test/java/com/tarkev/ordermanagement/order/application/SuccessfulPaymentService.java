package com.tarkev.ordermanagement.order.application;

import com.tarkev.ordermanagement.payment.application.*;
import com.tarkev.ordermanagement.payment.domain.RefundAttemptId;

class SuccessfulPaymentService implements PaymentService {

    @Override
    public PaymentResult pay(PaymentRequest request) {
        return PaymentResult.succeeded("pay_" + request.orderId().value());
    }

    @Override
    public RefundResult refund(RefundRequest request) {
        return RefundResult.succeeded("ref_" + request.refundAttemptId().value());
    }

    @Override
    public RefundLookupResult lookupRefund(RefundAttemptId refundAttemptId) {
        return new RefundLookupResult(RefundLookupStatus.NOT_FOUND, null);
    }
}
