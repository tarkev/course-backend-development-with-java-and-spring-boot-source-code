package com.tarkev.ordermanagement.payment.application;

public record RefundLookupResult(RefundLookupStatus status, String providerRefundId) {
}
