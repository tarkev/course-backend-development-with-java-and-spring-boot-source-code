package com.tarkev.ordermanagement.payment.integration.provider;

import com.tarkev.ordermanagement.payment.application.PaymentOutcomeUnknown;
import com.tarkev.ordermanagement.payment.application.PaymentRequest;
import com.tarkev.ordermanagement.payment.application.PaymentResult;
import com.tarkev.ordermanagement.payment.application.PaymentService;
import io.micrometer.core.annotation.Timed;

public class ProviderPaymentService implements PaymentService {

    private final ProviderPaymentClient client;

    public ProviderPaymentService(ProviderPaymentClient client) {
        this.client = client;
    }

    @Override
    @Timed(value = "payment.provider.duration",
            description = "Time spent on one payment call to the provider")
    public PaymentResult pay(PaymentRequest request) {
        ProviderPaymentResponse response = client.pay(new ProviderPaymentRequest(
                request.orderId().value().toString(), request.amountCents()));

        if ("approved".equals(response.status())) {
            return PaymentResult.succeeded(response.reference());
        }
        if ("declined".equals(response.status())) {
            return PaymentResult.declined("Declined by payment provider");
        }
        throw new PaymentOutcomeUnknown(
                "Unknown provider status: " + response.status(), null);
    }
}
