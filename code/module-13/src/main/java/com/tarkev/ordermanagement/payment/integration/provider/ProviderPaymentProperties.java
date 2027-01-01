package com.tarkev.ordermanagement.payment.integration.provider;

import java.net.URI;
import java.time.Duration;
import java.util.Objects;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "payment.provider")
public record ProviderPaymentProperties(
        URI baseUrl, Duration connectTimeout, Duration readTimeout) {

    public ProviderPaymentProperties {
        Objects.requireNonNull(baseUrl, "payment.provider.base-url is required");
        requirePositive(connectTimeout, "connect-timeout");
        requirePositive(readTimeout, "read-timeout");
        if (connectTimeout.compareTo(readTimeout) >= 0) {
            throw new IllegalArgumentException(
                    "payment.provider.connect-timeout must be shorter than read-timeout");
        }
    }

    private static void requirePositive(Duration timeout, String name) {
        Objects.requireNonNull(timeout, "payment.provider." + name + " is required");
        if (timeout.isZero() || timeout.isNegative()) {
            throw new IllegalArgumentException(
                    "payment.provider." + name + " must be positive");
        }
    }
}
