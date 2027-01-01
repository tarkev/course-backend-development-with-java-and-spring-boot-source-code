package com.tarkev.ordermanagement.payment.application;

public class PaymentOutcomeUnknown extends RuntimeException {

    public PaymentOutcomeUnknown(String message, Throwable cause) {
        super(message, cause);
    }
}
