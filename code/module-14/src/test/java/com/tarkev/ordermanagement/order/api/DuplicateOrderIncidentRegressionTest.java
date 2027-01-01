package com.tarkev.ordermanagement.order.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.tarkev.ordermanagement.ApiIntegrationTest;
import org.junit.jupiter.api.Test;

class DuplicateOrderIncidentRegressionTest extends ApiIntegrationTest {

    static final String KEYBOARD = "9ed4c9a9-8761-4e4f-9f50-aef83f14c13d";
    static final String KEY = "c2d4e6f8-1a3b-4c5d-8e7f-9a0b1c2d3e4f";

    @Test
    void retryAfterCommittedButUnobservedResponseReturnsOriginalOrder()
            throws Exception {
        // Given a keyboard in stock and a customer who chose key K1
        givenProduct(KEYBOARD, 8990, true, 10);

        // When the first Create Order commits but its response never arrives
        postOrder("customer-123", KEY, orderOf(KEYBOARD, 2))
                .andExpect(status().isCreated());
        String committedOrderId = jdbcTemplate.queryForObject(
                "SELECT id::text FROM orders", String.class);

        // And the client retries the same operation with the same key
        postOrder("customer-123", KEY, orderOf(KEYBOARD, 2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(committedOrderId));

        // Then there is still one Order, and the stock was taken once
        assertThat(rows("orders")).isEqualTo(1);
        assertThat(availableQuantity(KEYBOARD)).isEqualTo(8);
    }
}
