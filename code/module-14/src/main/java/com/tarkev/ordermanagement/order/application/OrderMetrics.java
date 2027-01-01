package com.tarkev.ordermanagement.order.application;

import com.tarkev.ordermanagement.inventory.domain.InsufficientInventory;
import com.tarkev.ordermanagement.product.application.ProductNotFound;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
public class OrderMetrics {

    private final MeterRegistry registry;

    public OrderMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    public void recordCreatedAfterCommit() {
        recordAfterCommit("success");
    }

    public void recordReplayedAfterCommit() {
        recordAfterCommit("replayed");
    }

    public void recordFailure(RuntimeException failure) {
        String reason = switch (failure) {
            case ProductNotFound e -> "product_not_found";
            case ProductNotOrderable e -> "product_not_orderable";
            case DuplicateProductLine e -> "duplicate_product_line";
            case InsufficientInventory e -> "insufficient_inventory";
            case IdempotencyKeyReused e -> "idempotency_key_reused";
            default -> null;
        };
        if (reason == null) {
            creations("technical_failure").increment();
        } else {
            creations("rejected", "reason", reason).increment();
        }
    }

    private void recordAfterCommit(String outcome) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            creations(outcome).increment(); // no transaction, e.g. a unit test
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCompletion(int status) {
                        creations(status == STATUS_COMMITTED
                                ? outcome : "technical_failure").increment();
                    }
                });
    }

    private Counter creations(String outcome, String... tags) {
        return Counter.builder("order.creations")
                .description("Create Order outcomes")
                .tag("outcome", outcome)
                .tags(tags)
                .register(registry);
    }
}
