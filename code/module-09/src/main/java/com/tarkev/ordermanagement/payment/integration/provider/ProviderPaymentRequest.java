package com.tarkev.ordermanagement.payment.integration.provider;

record ProviderPaymentRequest(String merchantReference, long amount) {
}
