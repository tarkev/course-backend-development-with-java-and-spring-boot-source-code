package com.tarkev.ordermanagement.payment.integration.provider;

import com.sun.net.httpserver.HttpServer;
import com.tarkev.ordermanagement.order.domain.OrderId;
import com.tarkev.ordermanagement.payment.application.PaymentOutcomeUnknown;
import com.tarkev.ordermanagement.payment.application.PaymentRequest;
import com.tarkev.ordermanagement.payment.application.PaymentService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.http.client.autoconfigure.HttpClientAutoConfiguration;
import org.springframework.boot.http.client.autoconfigure.imperative.ImperativeHttpClientAutoConfiguration;
import org.springframework.boot.restclient.autoconfigure.RestClientAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertTimeout;

@SpringBootTest(classes = ProviderPaymentConfiguration.class, properties = {
        "payment.provider.connect-timeout=200ms",
        "payment.provider.read-timeout=500ms"})
@ImportAutoConfiguration({RestClientAutoConfiguration.class,
        HttpClientAutoConfiguration.class,
        ImperativeHttpClientAutoConfiguration.class})
class ProviderPaymentConfigurationTest {

    static HttpServer provider;

    @DynamicPropertySource
    static void providerUrl(DynamicPropertyRegistry registry) throws IOException {
        provider = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        provider.createContext("/payments", exchange -> {
            try {
                Thread.sleep(Duration.ofSeconds(3));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            exchange.close();
        });
        provider.start();
        registry.add("payment.provider.base-url",
                () -> "http://localhost:" + provider.getAddress().getPort());
    }

    @AfterAll
    static void stopProvider() {
        provider.stop(0);
    }

    @Autowired
    PaymentService paymentService;

    @Test
    void configuredReadTimeoutEndsASlowCall() {
        PaymentRequest request = new PaymentRequest(new OrderId(UUID.randomUUID()), 14_999);

        assertTimeout(Duration.ofSeconds(1), () ->
                assertThatThrownBy(() -> paymentService.pay(request))
                        .isInstanceOf(PaymentOutcomeUnknown.class));
    }
}
