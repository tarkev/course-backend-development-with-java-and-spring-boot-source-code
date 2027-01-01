package com.tarkev.ordermanagement.payment.integration.provider;

record ProviderRefundResponse(String status, String reference, String reason) {
}
