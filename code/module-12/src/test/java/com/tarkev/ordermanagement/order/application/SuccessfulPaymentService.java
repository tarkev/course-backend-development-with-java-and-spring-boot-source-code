package com.tarkev.ordermanagement.order.application;

import com.tarkev.ordermanagement.payment.application.*;

class SuccessfulPaymentService implements PaymentService {

    @Override
    public PaymentResult pay(PaymentRequest request) {
        return PaymentResult.succeeded("pay_" + request.orderId().value());
    }
}
