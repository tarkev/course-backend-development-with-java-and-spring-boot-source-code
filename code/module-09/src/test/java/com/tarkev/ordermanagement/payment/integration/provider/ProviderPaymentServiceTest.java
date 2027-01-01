package com.tarkev.ordermanagement.payment.integration.provider;

import com.sun.net.httpserver.HttpServer;
import com.tarkev.ordermanagement.order.domain.OrderId;
import com.tarkev.ordermanagement.payment.application.PaymentOutcomeUnknown;
import com.tarkev.ordermanagement.payment.application.PaymentProviderUnavailable;
import com.tarkev.ordermanagement.payment.application.PaymentStatus;
import com.tarkev.ordermanagement.payment.application.PaymentRequest;
import com.tarkev.ordermanagement.payment.application.PaymentResult;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProviderPaymentServiceTest {

    private final PaymentRequest request =
            new PaymentRequest(new OrderId(UUID.randomUUID()), 14_999);

    private HttpServer provider;
    private ProviderPaymentService paymentService;

    @BeforeEach
    void startStubProvider() throws IOException {
        provider = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        provider.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        provider.start();

        RestClient restClient = RestClient.builder()
                .baseUrl("http://localhost:" + provider.getAddress().getPort())
                .requestFactory(ClientHttpRequestFactoryBuilder.detect().build(
                        HttpClientSettings.defaults().withReadTimeout(Duration.ofMillis(500))))
                .build();
        paymentService = new ProviderPaymentService(new ProviderPaymentClient(restClient));
    }

    @AfterEach
    void stopStubProvider() {
        provider.stop(0);
    }

    @Test
    void approvedPaymentSucceeds() {
        providerAnswers(200, """
                {"status": "approved", "reference": "pay_982173"}""", Duration.ZERO);

        PaymentResult result = paymentService.pay(request);

        assertThat(result.isSuccessful()).isTrue();
        assertThat(result.providerPaymentId()).isEqualTo("pay_982173");
    }

    @Test
    void declinedPaymentFails() {
        providerAnswers(200, """
                {"status": "declined"}""", Duration.ZERO);

        assertThat(paymentService.pay(request).status()).isEqualTo(PaymentStatus.DECLINED);
    }

    @Test
    void refusedRequestIsUnavailable() {
        providerAnswers(400, "{}", Duration.ZERO);

        assertThatThrownBy(() -> paymentService.pay(request))
                .isInstanceOf(PaymentProviderUnavailable.class);
    }

    @Test
    void serverErrorLeavesTheOutcomeUnknown() {
        providerAnswers(503, "{}", Duration.ZERO);

        assertThatThrownBy(() -> paymentService.pay(request))
                .isInstanceOf(PaymentOutcomeUnknown.class);
    }

    @Test
    void slowProviderIsATimeoutNotARejection() {
        providerAnswers(200, """
                {"status": "approved"}""", Duration.ofSeconds(2));

        assertThatThrownBy(() -> paymentService.pay(request))
                .isInstanceOf(PaymentOutcomeUnknown.class);
    }

    private void providerAnswers(int status, String json, Duration delay) {
        provider.createContext("/payments", exchange -> {
            try {
                Thread.sleep(delay);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            byte[] body = json.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
    }
}
