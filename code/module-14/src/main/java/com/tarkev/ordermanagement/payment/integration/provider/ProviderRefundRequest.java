package com.tarkev.ordermanagement.payment.integration.provider;

record ProviderRefundRequest(String paymentReference, String merchantReference, long amount) {
}
