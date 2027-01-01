package com.tarkev.ordermanagement.order;

import com.jayway.jsonpath.JsonPath;
import com.tarkev.ordermanagement.Race;
import com.tarkev.ordermanagement.StubPaymentProvider;
import com.tarkev.ordermanagement.StubPaymentProvider.RefundCall;
import com.tarkev.ordermanagement.TestcontainersConfiguration;
import com.tarkev.ordermanagement.inventory.application.InventoryRepository;
import com.tarkev.ordermanagement.inventory.domain.Inventory;
import com.tarkev.ordermanagement.order.application.*;
import com.tarkev.ordermanagement.order.domain.CustomerId;
import com.tarkev.ordermanagement.order.domain.OrderId;
import com.tarkev.ordermanagement.payment.application.RefundAttemptRepository;
import com.tarkev.ordermanagement.payment.domain.RefundAttemptId;
import com.tarkev.ordermanagement.payment.domain.RefundAttemptStatus;
import com.tarkev.ordermanagement.product.application.ProductRepository;
import com.tarkev.ordermanagement.product.domain.Product;
import com.tarkev.ordermanagement.product.domain.ProductId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static com.tarkev.ordermanagement.StubPaymentProvider.Behaviour.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest(properties = {"refund.requests.enabled=true",
        "refund.reconciliation.enabled=false",
        "payment.provider.connect-timeout=200ms",
        "payment.provider.read-timeout=500ms"})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class RefundWorkflowIntegrationTest {

    static StubPaymentProvider provider;

    @DynamicPropertySource
    static void providerUrl(DynamicPropertyRegistry registry) throws IOException {
        provider = new StubPaymentProvider(Duration.ofSeconds(2));
        registry.add("payment.provider.base-url", provider::baseUrl);
    }

    @Autowired MockMvc mvc;
    @Autowired CreateOrderUseCase createOrder;
    @Autowired PayOrderUseCase payOrder;
    @Autowired ReconcileRefundUseCase reconcileRefund;
    @Autowired ProductRepository productRepository;
    @Autowired InventoryRepository inventoryRepository;
    @Autowired TransactionTemplate transaction;
    @Autowired JdbcTemplate jdbcTemplate;

    @MockitoSpyBean RefundAttemptRepository refundAttempts;

    private final CustomerId customer = new CustomerId("customer-42");
    private OrderId orderId;

    @BeforeEach
    void paidOrderOfTwoKeyboards() {
        provider.reset();
        ProductId productId = ProductId.newId();
        transaction.executeWithoutResult(tx -> {
            productRepository.save(
                    Product.create(productId, "Mechanical keyboard", 14_999));
            inventoryRepository.save(Inventory.create(productId, 10));
        });
        orderId = createOrder.execute(new CreateOrderCommand(customer,
                new IdempotencyKey(UUID.randomUUID()),
                List.of(new CreateOrderCommand.Item(productId, 2)))).order().id();
        payOrder.execute(new PayOrderCommand(customer, orderId));
    }

    @Test
    void lateSuccessIsReconciledWithoutASecondRefund() throws Exception {
        provider.nextRefunds(SUCCEED_BUT_ANSWER_LATE);

        assertThat(refund()).isEqualTo("503 PAYMENT_PROVIDER_UNAVAILABLE");
        assertThat(attemptStatuses()).containsExactly("UNKNOWN");
        assertThat(refund()).isEqualTo("409 REFUND_IN_PROGRESS");

        assertThat(reconcile()).isEqualTo("SUCCEEDED");
        assertThat(customerSees()).isEqualTo("REFUNDED");
        assertThat(provider.refundCalls()).hasSize(1);
        assertThat(provider.refundsExecuted()).isOne();
    }

    @Test
    void localFailureAfterProviderSuccessIsRecovered() throws Exception {
        doThrow(new DataAccessResourceFailureException("Connection lost"))
                .doCallRealMethod()
                .when(refundAttempts).save(argThat(attempt ->
                        attempt.status() == RefundAttemptStatus.SUCCEEDED));

        assertThat(refund()).isEqualTo("500 INTERNAL_ERROR");
        assertThat(attemptStatuses()).containsExactly("PENDING");
        assertThat(customerSees()).isEqualTo("PAID");
        assertThat(provider.refundsExecuted()).isOne();

        assertThat(refund()).isEqualTo("409 REFUND_IN_PROGRESS");
        assertThat(reconcile()).isEqualTo("SUCCEEDED");
        assertThat(customerSees()).isEqualTo("REFUNDED");
        assertThat(provider.refundCalls()).hasSize(1);
        assertThat(provider.refundsExecuted()).isOne();
    }

    @Test
    void lostRequestIsResubmittedWithTheSameAttempt() throws Exception {
        provider.nextRefunds(LOSE_REQUEST);
        assertThat(refund()).isEqualTo("503 PAYMENT_PROVIDER_UNAVAILABLE");
        assertThat(provider.refundCalls()).isEmpty();

        provider.nextRefunds(SUCCEED);
        List<Object> outcomes = Race.run(this::reconcile, this::reconcile);

        assertThat(outcomes).containsExactly("SUCCEEDED", "SUCCEEDED");
        assertThat(provider.refundCalls()).isNotEmpty()
                .allSatisfy(call -> assertThat(call).isEqualTo(expectedCall()));
        assertThat(expectedCall().amount()).isEqualTo(29_998);
        assertThat(provider.refundsExecuted()).isOne();
        assertThat(customerSees()).isEqualTo("REFUNDED");
    }

    @Test
    void processingRefundStaysUnresolvedUntilTheProviderFinishes() throws Exception {
        provider.nextRefunds(PROCESS);

        assertThat(refund()).isEqualTo("503 PAYMENT_PROVIDER_UNAVAILABLE");
        assertThat(reconcile()).isEqualTo("UNKNOWN");
        assertThat(customerSees()).isEqualTo("PAID");

        provider.finishProcessing();
        assertThat(reconcile()).isEqualTo("SUCCEEDED");
        assertThat(customerSees()).isEqualTo("REFUNDED");
    }

    @Test
    void rejectionAllowsANewAttemptWithANewReference() throws Exception {
        provider.nextRefunds(REJECT);
        assertThat(refund()).isEqualTo("422 REFUND_REJECTED");
        assertThat(customerSees()).isEqualTo("PAID");

        provider.nextRefunds(SUCCEED);
        assertThat(refund()).isEqualTo("200 REFUNDED");
        assertThat(attemptStatuses())
                .containsExactlyInAnyOrder("REJECTED", "SUCCEEDED");
        assertThat(provider.refundCalls()).extracting(RefundCall::merchantReference)
                .doesNotHaveDuplicates();
    }

    @Test
    void concurrentAdministratorsRefundOnce() throws Exception {
        List<Object> outcomes = Race.run(this::refund, this::refund);

        assertThat(outcomes).contains("200 REFUNDED")
                .containsAnyOf("409 REFUND_IN_PROGRESS", "409 ORDER_NOT_REFUNDABLE");
        assertThat(attemptStatuses()).containsExactly("SUCCEEDED");
        assertThat(provider.refundCalls()).hasSize(1);
    }

    @Test
    void concurrentReconcilersApplyTheSuccessOnce() throws Exception {
        provider.nextRefunds(SUCCEED_BUT_ANSWER_LATE);
        assertThat(refund()).isEqualTo("503 PAYMENT_PROVIDER_UNAVAILABLE");

        List<Object> outcomes = Race.run(this::reconcile, this::reconcile);

        assertThat(outcomes).containsExactly("SUCCEEDED", "SUCCEEDED");
        assertThat(customerSees()).isEqualTo("REFUNDED");
        assertThat(provider.refundsExecuted()).isOne();
    }

    private String refund() throws Exception {
        MockHttpServletResponse response = mvc.perform(
                post("/api/v1/orders/{id}/refund", orderId.value())
                        .with(jwt().authorities(
                                new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andReturn().getResponse();
        String body = response.getContentAsString();
        return response.getStatus() + " " + JsonPath.read(body,
                response.getStatus() == 200 ? "$.status" : "$.code");
    }

    private String customerSees() throws Exception {
        String body = mvc.perform(get("/api/v1/orders/{id}", orderId.value())
                        .with(jwt().jwt(token -> token.subject(customer.value()))))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.status");
    }

    private String reconcile() {
        UUID attemptId = jdbcTemplate.queryForObject("SELECT id FROM refund_attempts"
                + " WHERE order_id = ?", UUID.class, orderId.value());
        return reconcileRefund.execute(new ReconcileRefundCommand(
                new RefundAttemptId(attemptId))).status().name();
    }

    private RefundCall expectedCall() {
        return jdbcTemplate.queryForObject("""
                SELECT p.provider_reference, r.id, r.amount_cents
                FROM refund_attempts r
                JOIN payment_attempts p ON p.id = r.payment_attempt_id
                WHERE r.order_id = ? AND p.status = 'SUCCEEDED'
                """, (row, n) -> new RefundCall(row.getString(1),
                        row.getString(2), row.getLong(3)), orderId.value());
    }

    private List<String> attemptStatuses() {
        return jdbcTemplate.queryForList("SELECT status FROM refund_attempts"
                + " WHERE order_id = ?", String.class, orderId.value());
    }
}
