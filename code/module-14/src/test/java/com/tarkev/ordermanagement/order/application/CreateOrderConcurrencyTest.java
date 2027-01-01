package com.tarkev.ordermanagement.order.application;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;

import com.tarkev.ordermanagement.ApiIntegrationTest;
import com.tarkev.ordermanagement.Race;
import com.tarkev.ordermanagement.order.domain.CustomerId;
import com.tarkev.ordermanagement.product.domain.ProductId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

class CreateOrderConcurrencyTest extends ApiIntegrationTest {

    static final String KEYBOARD = "9ed4c9a9-8761-4e4f-9f50-aef83f14c13d";

    @Autowired
    CreateOrderUseCase createOrder;
    @Autowired
    TransactionTemplate transaction;

    @BeforeEach
    void givenKeyboardInStock() {
        givenProduct(KEYBOARD, 8990, true, 10);
    }

    @Test
    void sameKeyWaitingOnUncommittedClaimReplaysTheWinner() throws Exception {
        CreateOrderCommand command = command(UUID.randomUUID(), 2);
        List<Future<CreateOrderResult>> workers = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            transaction.executeWithoutResult(tx -> {
                jdbcTemplate.queryForList("SELECT * FROM inventory "
                        + "WHERE product_id = ?::uuid FOR UPDATE", KEYBOARD);
                workers.add(executor.submit(() -> createOrder.execute(command)));
                workers.add(executor.submit(() -> createOrder.execute(command)));
                awaitBlockedTransactions(2);
            });
            CreateOrderResult first = workers.get(0).get(5, SECONDS);
            CreateOrderResult second = workers.get(1).get(5, SECONDS);

            assertThat(List.of(first.outcome(), second.outcome()))
                    .containsExactlyInAnyOrder(CreateOrderResult.Outcome.CREATED,
                            CreateOrderResult.Outcome.REPLAYED);
            assertThat(first.order().id()).isEqualTo(second.order().id());
        }
        assertThat(rows("orders")).isEqualTo(1);
        assertThat(rows("order_items")).isEqualTo(1);
        assertThat(rows("idempotency_records")).isEqualTo(1);
        assertThat(availableQuantity(KEYBOARD)).isEqualTo(8);
    }

    @Test
    void sameKeyWithDifferentQuantitiesCommitsOneRequest() throws Exception {
        UUID key = UUID.randomUUID();

        assertThat(Race.run(() -> create(key, 1), () -> create(key, 2)))
                .containsExactlyInAnyOrder("CREATED", "IdempotencyKeyReused");
        int ordered = jdbcTemplate.queryForObject(
                "SELECT quantity FROM order_items", Integer.class);
        assertThat(availableQuantity(KEYBOARD)).isEqualTo(10 - ordered);
    }

    @Test
    void sameKeyForTheLastUnitReplaysInsteadOfFailing() throws Exception {
        jdbcTemplate.update("UPDATE inventory SET available_quantity = 1");
        UUID key = UUID.randomUUID();

        assertThat(Race.run(() -> create(key, 1), () -> create(key, 1)))
                .containsExactlyInAnyOrder("CREATED", "REPLAYED");
        assertThat(availableQuantity(KEYBOARD)).isZero();
    }

    @Test
    void differentKeysStillCompeteForInventory() throws Exception {
        jdbcTemplate.update("UPDATE inventory SET available_quantity = 1");

        assertThat(Race.run(() -> create(UUID.randomUUID(), 1),
                () -> create(UUID.randomUUID(), 1)))
                .containsExactlyInAnyOrder("CREATED", "InsufficientInventory");
        assertThat(rows("idempotency_records")).isEqualTo(1);
    }

    private String create(UUID key, int quantity) {
        return createOrder.execute(command(key, quantity)).outcome().name();
    }

    private static CreateOrderCommand command(UUID key, int quantity) {
        return new CreateOrderCommand(new CustomerId("customer-123"),
                new IdempotencyKey(key),
                List.of(new CreateOrderCommand.Item(
                        new ProductId(UUID.fromString(KEYBOARD)), quantity)));
    }
}
