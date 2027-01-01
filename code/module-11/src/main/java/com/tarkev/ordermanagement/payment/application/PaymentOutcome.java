package com.tarkev.ordermanagement.payment.application;

public enum PaymentOutcome {
    SUCCEEDED, DECLINED, UNKNOWN, UNAVAILABLE;

    public static PaymentOutcome of(PaymentResult result) {
        return result.isSuccessful() ? SUCCEEDED : DECLINED;
    }

    public static PaymentOutcome of(RuntimeException failure) {
        return failure instanceof PaymentProviderUnavailable
                ? UNAVAILABLE : UNKNOWN;
    }
}
