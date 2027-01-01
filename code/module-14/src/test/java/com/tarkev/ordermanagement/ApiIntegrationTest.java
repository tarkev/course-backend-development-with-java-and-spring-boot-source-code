package com.tarkev.ordermanagement;

import com.jayway.jsonpath.JsonPath;
import com.tarkev.ordermanagement.payment.application.PaymentService;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
public abstract class ApiIntegrationTest {

    @Autowired
    protected MockMvc mvc;
    @Autowired
    protected JdbcTemplate jdbcTemplate;
    @MockitoBean
    protected PaymentService paymentService;

    @BeforeEach
    void startFromEmptyTables() {
        jdbcTemplate.execute("TRUNCATE refund_attempts, idempotency_records, "
                + "payment_attempts, order_items, orders, inventory, products");
    }

    protected void givenProduct(String id, long priceCents, boolean active,
            int stock) {
        jdbcTemplate.update("INSERT INTO products (id, name, price_cents, "
                + "active) VALUES (?::uuid, ?, ?, ?)",
                id, "Product " + id, priceCents, active);
        jdbcTemplate.update("INSERT INTO inventory (product_id, "
                + "available_quantity) VALUES (?::uuid, ?)", id, stock);
    }

    protected int availableQuantity(String productId) {
        return jdbcTemplate.queryForObject("SELECT available_quantity "
                + "FROM inventory WHERE product_id = ?::uuid",
                Integer.class, productId);
    }

    protected ResultActions postOrder(String subject, String json)
            throws Exception {
        return postOrder(subject, UUID.randomUUID().toString(), json);
    }

    protected ResultActions postOrder(String subject, String idempotencyKey,
            String json) throws Exception {
        return mvc.perform(post("/api/v1/orders").with(customer(subject))
                .header("Idempotency-Key", idempotencyKey)
                .contentType(APPLICATION_JSON).content(json));
    }

    protected void awaitBlockedTransactions(int expected) {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (jdbcTemplate.queryForObject("SELECT count(*) FROM pg_locks "
                + "WHERE NOT granted", Integer.class) < expected) {
            assertThat(System.nanoTime()).isLessThan(deadline);
            Thread.onSpinWait();
        }
    }

    protected int rows(String table) {
        return jdbcTemplate.queryForObject(
                "SELECT count(*) FROM " + table, Integer.class);
    }

    protected String createOrder(String subject, String productId,
            int quantity) throws Exception {
        String body = postOrder(subject, orderOf(productId, quantity))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    protected static String orderOf(String productId, int quantity) {
        return """
                {"items": [{"productId": "%s", "quantity": %d}]}
                """.formatted(productId, quantity);
    }

    protected static RequestPostProcessor customer(String subject) {
        return jwt().jwt(token -> token.subject(subject));
    }
}
