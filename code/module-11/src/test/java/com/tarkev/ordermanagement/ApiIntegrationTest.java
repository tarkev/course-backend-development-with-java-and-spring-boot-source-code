package com.tarkev.ordermanagement;

import com.jayway.jsonpath.JsonPath;
import com.tarkev.ordermanagement.payment.application.PaymentService;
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
        jdbcTemplate.execute("TRUNCATE payment_attempts, order_items, "
                + "orders, inventory, products");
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
        return mvc.perform(post("/api/v1/orders").with(customer(subject))
                .contentType(APPLICATION_JSON).content(json));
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
