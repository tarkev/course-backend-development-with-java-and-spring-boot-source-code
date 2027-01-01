package com.tarkev.ordermanagement.payment.integration.provider;

import com.tarkev.ordermanagement.payment.application.PaymentOutcomeUnknown;
import com.tarkev.ordermanagement.payment.application.PaymentProviderUnavailable;
import java.net.ConnectException;
import java.net.UnknownHostException;
import java.util.Optional;
import org.springframework.http.MediaType;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

public class ProviderPaymentClient {

    private final RestClient restClient;

    public ProviderPaymentClient(RestClient restClient) {
        this.restClient = restClient;
    }

    ProviderPaymentResponse pay(ProviderPaymentRequest request) {
        ProviderPaymentResponse response;
        try {
            response = restClient.post()
                    .uri("/payments")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(ProviderPaymentResponse.class);
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().is4xxClientError()) {
                throw new PaymentProviderUnavailable(
                        "Provider answered " + exception.getStatusCode(),
                        exception);
            }
            throw new PaymentOutcomeUnknown(
                    "Provider answered " + exception.getStatusCode(), exception);
        } catch (RestClientException exception) {
            throw noUsableAnswer(exception);
        }
        if (response == null) {
            throw new PaymentOutcomeUnknown("Provider sent no body", null);
        }
        return response;
    }

    ProviderRefundResponse refund(ProviderRefundRequest request) {
        ProviderRefundResponse response;
        try {
            response = restClient.post()
                    .uri("/refunds")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(ProviderRefundResponse.class);
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().is4xxClientError()) {
                throw new PaymentProviderUnavailable(
                        "Provider refused refund: " + exception.getStatusCode(),
                        exception);
            }
            throw new PaymentOutcomeUnknown(
                    "Provider answered " + exception.getStatusCode(), exception);
        } catch (RestClientException exception) {
            throw noUsableAnswer(exception);
        }
        if (response == null) {
            throw new PaymentOutcomeUnknown("Provider sent no body", null);
        }
        return response;
    }

    Optional<ProviderRefundResponse> lookupRefund(String merchantReference) {
        ProviderRefundResponse response;
        try {
            response = restClient.get()
                    .uri("/refunds?merchantReference={reference}", merchantReference)
                    .retrieve()
                    .body(ProviderRefundResponse.class);
        } catch (HttpClientErrorException.NotFound notFound) {
            return Optional.empty();
        } catch (RestClientException exception) {
            throw new PaymentProviderUnavailable("Refund lookup failed", exception);
        }
        if (response == null) {
            throw new PaymentProviderUnavailable("Provider sent no body", null);
        }
        return Optional.of(response);
    }

    private static RuntimeException noUsableAnswer(RestClientException exception) {
        if (causedBy(exception, ConnectException.class)
                || causedBy(exception, UnknownHostException.class)) {
            return new PaymentProviderUnavailable(
                    "Could not connect to provider", exception);
        }
        return new PaymentOutcomeUnknown("No usable answer from provider", exception);
    }

    private static boolean causedBy(Throwable exception, Class<?> type) {
        for (Throwable cause = exception; cause != null;
                cause = cause.getCause()) {
            if (type.isInstance(cause)) {
                return true;
            }
        }
        return false;
    }
}
