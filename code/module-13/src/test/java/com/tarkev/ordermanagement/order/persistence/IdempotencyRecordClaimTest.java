package com.tarkev.ordermanagement.order.persistence;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;

import com.tarkev.ordermanagement.ApiIntegrationTest;
import com.tarkev.ordermanagement.order.application.*;
import com.tarkev.ordermanagement.order.domain.CustomerId;
import com.tarkev.ordermanagement.order.domain.OrderId;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

class IdempotencyRecordClaimTest extends ApiIntegrationTest {

    static final IdempotencyKey KEY = new IdempotencyKey(
            UUID.fromString("3f1c2a9e-5b7d-4e8a-9c0f-1d2e3f4a5b6c"));

    @Autowired
    IdempotencyRecordRepository claims;
    @Autowired
    TransactionTemplate transaction;

    @Test
    void waitingClaimLosesWhenFirstClaimCommits() throws Exception {
        assertThat(race(false)).isFalse();
        assertThat(rows("idempotency_records")).isEqualTo(1);
    }

    @Test
    void waitingClaimWinsWhenFirstClaimRollsBack() throws Exception {
        assertThat(race(true)).isTrue();
        assertThat(rows("idempotency_records")).isEqualTo(1);
    }

    private boolean race(boolean firstRollsBack) throws Exception {
        CountDownLatch claimed = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            Future<Boolean> first = executor.submit(() ->
                    transaction.execute(status -> {
                        boolean won = claimWithOrder();
                        claimed.countDown();
                        await(release);
                        if (firstRollsBack) {
                            status.setRollbackOnly();
                        }
                        return won;
                    }));
            assertThat(claimed.await(5, SECONDS)).isTrue();

            Future<Boolean> second = executor.submit(() ->
                    transaction.execute(status -> claimWithOrder()));
            awaitBlockedTransactions(1);
            release.countDown();

            assertThat(first.get(5, SECONDS)).isTrue();
            return second.get(5, SECONDS);
        }
    }

    private boolean claimWithOrder() {
        OrderId orderId = OrderId.newId();
        boolean won = claims.tryClaim(new IdempotencyRecord(
                new CustomerId("customer-123"), KEY,
                new RequestFingerprint("a".repeat(64)),
                orderId, Instant.now()));
        if (won) {
            jdbcTemplate.update("INSERT INTO orders (id, customer_id, status, "
                    + "created_at) VALUES (?, 'customer-123', 'UNPAID', now())",
                    orderId.value());
        }
        return won;
    }

    private static void await(CountDownLatch latch) {
        try {
            assertThat(latch.await(5, SECONDS)).isTrue();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
    }
}
