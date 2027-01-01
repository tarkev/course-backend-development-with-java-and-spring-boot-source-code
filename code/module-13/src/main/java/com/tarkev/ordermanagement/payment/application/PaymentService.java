package com.tarkev.ordermanagement.payment.application;

public interface PaymentService {

    PaymentResult pay(PaymentRequest request);
}
