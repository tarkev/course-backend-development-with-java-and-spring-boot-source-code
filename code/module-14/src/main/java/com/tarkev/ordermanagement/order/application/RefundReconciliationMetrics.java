package com.tarkev.ordermanagement.order.application;

import com.tarkev.ordermanagement.payment.application.RefundLookupStatus;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class RefundReconciliationMetrics {

    private static final String UNAVAILABLE = "unavailable";

    private final Map<String, Counter> lookups = new HashMap<>();

    public RefundReconciliationMetrics(MeterRegistry registry) {
        for (String lookup : List.of("succeeded", "rejected", "processing",
                "not_found", UNAVAILABLE)) {
            lookups.put(lookup, Counter.builder("refund.reconciliations")
                    .description("Refund reconciliations by provider lookup answer")
                    .tag("lookup", lookup)
                    .register(registry));
        }
    }

    public void recordLookup(RefundLookupStatus status) {
        lookups.get(status.name().toLowerCase(Locale.ROOT)).increment();
    }

    public void recordLookupFailure() {
        lookups.get(UNAVAILABLE).increment();
    }
}
