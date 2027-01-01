package com.tarkev.ordermanagement.order.api;

import com.tarkev.ordermanagement.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestPropertySource(properties = "refund.requests.enabled=false")
class RefundsDisabledIntegrationTest extends ApiIntegrationTest {

    @Test
    void adminCannotRefundWhileRefundsAreDisabled() throws Exception {
        mvc.perform(post("/api/v1/orders/{orderId}/refund",
                        "08ce56dc-1941-49d6-b8a3-31f59f018f61")
                        .with(jwt().jwt(token -> token.subject("admin-7"))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

        verifyNoInteractions(paymentService);
    }
}
