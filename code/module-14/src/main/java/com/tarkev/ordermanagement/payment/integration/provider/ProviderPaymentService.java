package com.tarkev.ordermanagement.payment.integration.provider;

import com.tarkev.ordermanagement.payment.application.PaymentOutcomeUnknown;
import com.tarkev.ordermanagement.payment.application.PaymentProviderUnavailable;
import com.tarkev.ordermanagement.payment.application.PaymentRequest;
import com.tarkev.ordermanagement.payment.application.PaymentResult;
import com.tarkev.ordermanagement.payment.application.PaymentService;
import com.tarkev.ordermanagement.payment.application.RefundLookupResult;
import com.tarkev.ordermanagement.payment.application.RefundLookupStatus;
import com.tarkev.ordermanagement.payment.application.RefundRequest;
import com.tarkev.ordermanagement.payment.application.RefundResult;
import com.tarkev.ordermanagement.payment.domain.RefundAttemptId;
import io.micrometer.core.annotation.Timed;
import java.util.Optional;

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

    @Override
    @Timed("payment.provider.duration")
    public RefundResult refund(RefundRequest request) {
        ProviderRefundResponse response = client.refund(new ProviderRefundRequest(
                request.providerPaymentId(),
                request.refundAttemptId().value().toString(),
                request.amountCents()));

        if ("succeeded".equals(response.status()) && response.reference() != null) {
            return RefundResult.succeeded(response.reference());
        }
        if ("rejected".equals(response.status())) {
            return RefundResult.rejected(rejectionReason(response.reason()));
        }
        throw new PaymentOutcomeUnknown(
                "Refund not confirmed, provider status: " + response.status(), null);
    }

    @Override
    @Timed("payment.provider.duration")
    public RefundLookupResult lookupRefund(RefundAttemptId refundAttemptId) {
        Optional<ProviderRefundResponse> found =
                client.lookupRefund(refundAttemptId.value().toString());
        if (found.isEmpty()) {
            return new RefundLookupResult(RefundLookupStatus.NOT_FOUND, null);
        }
        ProviderRefundResponse response = found.get();
        if ("succeeded".equals(response.status()) && response.reference() != null) {
            return new RefundLookupResult(
                    RefundLookupStatus.SUCCEEDED, response.reference());
        }
        if ("rejected".equals(response.status())) {
            return new RefundLookupResult(RefundLookupStatus.REJECTED, null);
        }
        if ("processing".equals(response.status())) {
            return new RefundLookupResult(RefundLookupStatus.PROCESSING, null);
        }
        throw new PaymentProviderUnavailable(
                "Unusable refund lookup, provider status: " + response.status(), null);
    }

    private static String rejectionReason(String providerReason) {
        return switch (String.valueOf(providerReason)) {
            case "already_refunded" -> "Payment already refunded";
            case "payment_not_refundable" -> "Payment not refundable";
            case "unknown_payment" -> "Payment unknown to provider";
            default -> "Rejected by payment provider";
        };
    }
}
