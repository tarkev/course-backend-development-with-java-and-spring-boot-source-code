package com.tarkev.ordermanagement.payment.application;

public record PaymentResult(
        PaymentStatus status, String providerPaymentId, String declineReason) {

    public static PaymentResult succeeded(String providerPaymentId) {
        return new PaymentResult(PaymentStatus.SUCCEEDED, providerPaymentId, null);
    }

    public static PaymentResult declined(String reason) {
        return new PaymentResult(PaymentStatus.DECLINED, null, reason);
    }

    public boolean isSuccessful() {
        return status == PaymentStatus.SUCCEEDED;
    }
}
