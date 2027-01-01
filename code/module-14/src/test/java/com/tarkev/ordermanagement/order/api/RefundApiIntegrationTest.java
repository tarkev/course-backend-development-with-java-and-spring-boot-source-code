package com.tarkev.ordermanagement.order.api;

import com.tarkev.ordermanagement.ApiIntegrationTest;
import com.tarkev.ordermanagement.payment.application.PaymentOutcomeUnknown;
import com.tarkev.ordermanagement.payment.application.PaymentResult;
import com.tarkev.ordermanagement.payment.application.RefundResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class RefundApiIntegrationTest extends ApiIntegrationTest {

    static final String KEYBOARD = "9ed4c9a9-8761-4e4f-9f50-aef83f14c13d";
    static final String REFUND = "/api/v1/orders/{orderId}/refund";

    String orderId;

    @BeforeEach
    void paidOrder() throws Exception {
        givenProduct(KEYBOARD, 6000, true, 10);
        orderId = createOrder("customer-123", KEYBOARD, 2);
        given(paymentService.pay(any())).willReturn(
                PaymentResult.succeeded("pay_01JY8V84C3KDX6Y2S1ZH73Q4MA"));
        mvc.perform(post("/api/v1/orders/{id}/pay", orderId)
                        .with(customer("customer-123")))
                .andExpect(status().isOk());
    }

    @Test
    void adminRefundsPaidOrder() throws Exception {
        given(paymentService.refund(any())).willReturn(
                RefundResult.succeeded("ref_01JY8WC9W7RX0X4VR0CY5MJ2TA"));

        mvc.perform(post(REFUND, orderId).with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REFUNDED"))
                .andExpect(content().string(not(containsString("ref_"))));

        assertThat(refundStatuses()).isEqualTo("SUCCEEDED");
    }

    @Test
    void owningCustomerIsForbidden() throws Exception {
        mvc.perform(post(REFUND, orderId).with(customer("customer-123")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

        verify(paymentService, never()).refund(any());
        assertThat(rows("refund_attempts")).isZero();
    }

    @Test
    void retryAfterSuccessIsNotRefundable() throws Exception {
        given(paymentService.refund(any())).willReturn(
                RefundResult.succeeded("ref_01JY8WC9W7RX0X4VR0CY5MJ2TA"));
        mvc.perform(post(REFUND, orderId).with(admin()))
                .andExpect(status().isOk());

        mvc.perform(post(REFUND, orderId).with(admin()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ORDER_NOT_REFUNDABLE"));
        verify(paymentService, times(1)).refund(any());
    }

    @Test
    void unknownOutcomeIs503ThenRefundInProgress() throws Exception {
        given(paymentService.refund(any())).willThrow(
                new PaymentOutcomeUnknown("read timeout after 3s", null));

        mvc.perform(post(REFUND, orderId).with(admin()))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code")
                        .value("PAYMENT_PROVIDER_UNAVAILABLE"))
                .andExpect(content().string(not(containsString("timeout"))));
        assertThat(refundStatuses()).isEqualTo("UNKNOWN");

        mvc.perform(post(REFUND, orderId).with(admin()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REFUND_IN_PROGRESS"));
        verify(paymentService, times(1)).refund(any());
        mvc.perform(get("/api/v1/orders/{id}", orderId)
                        .with(customer("customer-123")))
                .andExpect(jsonPath("$.status").value("PAID"));
    }

    private static RequestPostProcessor admin() {
        return jwt().jwt(token -> token.subject("admin-7"))
                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    private String refundStatuses() {
        return String.join(",", jdbcTemplate.queryForList(
                "SELECT status FROM refund_attempts ORDER BY created_at",
                String.class));
    }
}
