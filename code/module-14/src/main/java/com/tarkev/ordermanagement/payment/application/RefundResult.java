package com.tarkev.ordermanagement.payment.application;

public record RefundResult(
        RefundResultStatus status, String providerRefundId, String rejectionReason) {

    public static RefundResult succeeded(String providerRefundId) {
        return new RefundResult(RefundResultStatus.SUCCEEDED, providerRefundId, null);
    }

    public static RefundResult rejected(String reason) {
        return new RefundResult(RefundResultStatus.REJECTED, null, reason);
    }

    public boolean isSuccessful() {
        return status == RefundResultStatus.SUCCEEDED;
    }
}
