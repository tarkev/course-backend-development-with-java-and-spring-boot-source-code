package com.tarkev.ordermanagement.order.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.jayway.jsonpath.JsonPath;
import com.tarkev.ordermanagement.ApiIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CreateOrderIdempotencyApiTest extends ApiIntegrationTest {

    static final String KEYBOARD = "9ed4c9a9-8761-4e4f-9f50-aef83f14c13d";
    static final String MOUSE = "1b7e6d3c-2f4a-4b8e-9c1d-5e6f7a8b9c0d";
    static final String KEY = "4b0c7f5e-8a2d-4e61-b3c9-7d1e2f3a4b5c";

    @BeforeEach
    void givenKeyboardInStock() {
        givenProduct(KEYBOARD, 8990, true, 10);
    }

    @Test
    void requiresIdempotencyKey() throws Exception {
        mvc.perform(post("/api/v1/orders").with(customer("customer-123"))
                        .contentType(APPLICATION_JSON).content(orderOf(KEYBOARD, 2)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        assertThat(rows("orders")).isZero();
    }

    @Test
    void rejectsMalformedIdempotencyKey() throws Exception {
        postOrder("customer-123", "not-a-uuid", orderOf(KEYBOARD, 2))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        assertThat(availableQuantity(KEYBOARD)).isEqualTo(10);
    }

    @Test
    void replaysSameRequestWithoutSecondOrder() throws Exception {
        String created = postOrder("customer-123", KEY, orderOf(KEYBOARD, 2))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String orderId = JsonPath.read(created, "$.id");

        postOrder("customer-123", KEY, orderOf(KEYBOARD, 2))
                .andExpect(status().isOk())
                .andExpect(header().string("Location", "/api/v1/orders/" + orderId))
                .andExpect(jsonPath("$.id").value(orderId));
        assertThat(rows("orders")).isEqualTo(1);
        assertThat(rows("idempotency_records")).isEqualTo(1);
        assertThat(availableQuantity(KEYBOARD)).isEqualTo(8);
    }

    @Test
    void rejectsSameKeyForDifferentRequest() throws Exception {
        String orderId = createdOrderId("customer-123", KEY, 1);

        postOrder("customer-123", KEY, orderOf(KEYBOARD, 2))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED"));
        assertThat(availableQuantity(KEYBOARD)).isEqualTo(9);
        assertThat(jdbcTemplate.queryForObject("SELECT order_id::text FROM "
                + "idempotency_records", String.class)).isEqualTo(orderId);
    }

    @Test
    void treatsNewKeyWithSameBodyAsNewOrder() throws Exception {
        String first = createdOrderId("customer-123", KEY, 2);
        String second = createdOrderId("customer-123",
                "0d9f8e7c-6b5a-4c3d-8e2f-1a0b9c8d7e6f", 2);

        assertThat(second).isNotEqualTo(first);
        assertThat(availableQuantity(KEYBOARD)).isEqualTo(6);
    }

    @Test
    void scopesKeysToTheCustomer() throws Exception {
        String ownOrder = createdOrderId("customer-a", KEY, 1);
        String otherOrder = createdOrderId("customer-b", KEY, 1);

        assertThat(otherOrder).isNotEqualTo(ownOrder);
        assertThat(rows("idempotency_records")).isEqualTo(2);
    }

    @Test
    void replaysOriginalOrderAfterProductChanges() throws Exception {
        String orderId = createdOrderId("customer-123", KEY, 1);
        jdbcTemplate.update("UPDATE products SET price_cents = 9990, "
                + "active = false WHERE id = ?::uuid", KEYBOARD);

        postOrder("customer-123", KEY, orderOf(KEYBOARD, 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(orderId))
                .andExpect(jsonPath("$.items[0].unitPriceCents").value(8990));
    }

    @Test
    void replaysCurrentOrderState() throws Exception {
        String orderId = createdOrderId("customer-123", KEY, 1);
        jdbcTemplate.update(
                "UPDATE orders SET status = 'CANCELLED' WHERE id = ?::uuid", orderId);

        postOrder("customer-123", KEY, orderOf(KEYBOARD, 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        assertThat(rows("orders")).isEqualTo(1);
    }

    @Test
    void failedCreationReleasesKey() throws Exception {
        givenProduct(MOUSE, 2490, true, 1);
        String twoKeyboardsFiveMice = """
                {"items": [{"productId": "%s", "quantity": 2},
                           {"productId": "%s", "quantity": 5}]}
                """.formatted(KEYBOARD, MOUSE);

        postOrder("customer-123", KEY, twoKeyboardsFiveMice)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_INVENTORY"));
        assertThat(rows("idempotency_records")).isZero();
        assertThat(rows("orders")).isZero();
        assertThat(availableQuantity(KEYBOARD)).isEqualTo(10);

        jdbcTemplate.update("UPDATE inventory SET available_quantity = 5 "
                + "WHERE product_id = ?::uuid", MOUSE);
        postOrder("customer-123", KEY, twoKeyboardsFiveMice)
                .andExpect(status().isCreated());
    }

    private String createdOrderId(String subject, String key, int quantity)
            throws Exception {
        String body = postOrder(subject, key, orderOf(KEYBOARD, quantity))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }
}
