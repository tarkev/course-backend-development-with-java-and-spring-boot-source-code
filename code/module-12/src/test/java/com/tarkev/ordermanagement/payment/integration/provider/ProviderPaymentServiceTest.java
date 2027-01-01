package com.tarkev.ordermanagement.payment.integration.provider;

import com.sun.net.httpserver.HttpServer;
import com.tarkev.ordermanagement.order.domain.OrderId;
import com.tarkev.ordermanagement.payment.application.PaymentOutcomeUnknown;
import com.tarkev.ordermanagement.payment.application.PaymentProviderUnavailable;
import com.tarkev.ordermanagement.payment.application.PaymentRequest;
import com.tarkev.ordermanagement.payment.application.PaymentResult;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProviderPaymentServiceTest {

    record ReceivedRequest(String method, String path, String contentType,
            String body) {
    }

    private final OrderId orderId = new OrderId(UUID.randomUUID());
    private final PaymentRequest request = new PaymentRequest(orderId, 14_999);
    private final List<ReceivedRequest> received = new CopyOnWriteArrayList<>();

    private HttpServer provider;
    private ProviderPaymentService paymentService;

    @BeforeEach
    void startStubProvider() throws IOException {
        provider = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        provider.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        provider.start();

        HttpClientSettings timeouts = HttpClientSettings.defaults()
                .withTimeouts(Duration.ofMillis(200), Duration.ofMillis(500));
        RestClient restClient = RestClient.builder()
                .baseUrl("http://localhost:" + provider.getAddress().getPort())
                .requestFactory(ClientHttpRequestFactoryBuilder.detect().build(timeouts))
                .build();
        paymentService = new ProviderPaymentService(new ProviderPaymentClient(restClient));
    }

    @AfterEach
    void stopStubProvider() {
        provider.stop(0);
    }

    @Test
    void sendsTheOrderAndItsAmountInCents() {
        providerAnswers(200, """
                {"status": "approved", "reference": "pay_982173"}""", Duration.ZERO);

        PaymentResult result = paymentService.pay(request);

        assertThat(result).isEqualTo(PaymentResult.succeeded("pay_982173"));
        assertThat(received).hasSize(1);
        ReceivedRequest sent = received.getFirst();
        assertThat(sent.method()).isEqualTo("POST");
        assertThat(sent.path()).isEqualTo("/payments");
        assertThat(sent.contentType()).isEqualTo("application/json");
        JsonNode json = JsonMapper.shared().readTree(sent.body());
        assertThat(json.get("merchantReference").asString())
                .isEqualTo(orderId.value().toString());
        assertThat(json.get("amount").asLong()).isEqualTo(14_999);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            200 | {"status": "declined"}   | DECLINED
            200 | {"status": "review"}     | PaymentOutcomeUnknown
            200 | {"status":               | PaymentOutcomeUnknown
            401 | {"error": "invalid key"} | PaymentProviderUnavailable
            503 | {}                       | PaymentOutcomeUnknown
            """)
    void classifiesEveryProviderAnswer(int status, String body, String expected) {
        providerAnswers(status, body, Duration.ZERO);

        String outcome;
        try {
            outcome = paymentService.pay(request).status().name();
        } catch (RuntimeException failure) {
            outcome = failure.getClass().getSimpleName();
        }
        assertThat(outcome).isEqualTo(expected);
    }

    @Test
    void slowProviderIsAnUnknownOutcomeNotADecline() {
        providerAnswers(200, """
                {"status": "approved", "reference": "pay_982173"}""",
                Duration.ofSeconds(2));

        assertThatThrownBy(() -> paymentService.pay(request))
                .isInstanceOf(PaymentOutcomeUnknown.class);
    }

    @Test
    void refusedConnectionMeansNothingWasSent() {
        provider.stop(0);

        assertThatThrownBy(() -> paymentService.pay(request))
                .isInstanceOf(PaymentProviderUnavailable.class)
                .hasMessage("Could not connect to provider");
    }

    private void providerAnswers(int status, String json, Duration delay) {
        provider.createContext("/payments", exchange -> {
            received.add(new ReceivedRequest(exchange.getRequestMethod(),
                    exchange.getRequestURI().getPath(),
                    exchange.getRequestHeaders().getFirst("Content-Type"),
                    new String(exchange.getRequestBody().readAllBytes(),
                            StandardCharsets.UTF_8)));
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
