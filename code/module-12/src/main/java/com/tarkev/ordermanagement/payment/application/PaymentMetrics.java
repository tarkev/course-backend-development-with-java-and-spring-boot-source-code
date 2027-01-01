package com.tarkev.ordermanagement.payment.application;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class PaymentMetrics {

    private final Map<PaymentOutcome, Counter> attempts =
            new EnumMap<>(PaymentOutcome.class);

    public PaymentMetrics(MeterRegistry registry) {
        for (PaymentOutcome outcome : PaymentOutcome.values()) {
            attempts.put(outcome, Counter.builder("payment.attempts")
                    .description("Payment executions sent to the provider")
                    .tag("outcome", outcome.name().toLowerCase(Locale.ROOT))
                    .register(registry));
        }
    }

    public void recordAttempt(PaymentOutcome outcome) {
        attempts.get(outcome).increment();
    }
}
