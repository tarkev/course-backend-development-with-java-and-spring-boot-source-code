package com.tarkev.ordermanagement.payment.application;

import com.tarkev.ordermanagement.payment.domain.RefundAttemptId;

public interface PaymentService {

    PaymentResult pay(PaymentRequest request);

    RefundResult refund(RefundRequest request);

    RefundLookupResult lookupRefund(RefundAttemptId refundAttemptId);
}
