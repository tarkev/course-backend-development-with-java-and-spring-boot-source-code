package com.tarkev.ordermanagement.order.api;

import com.jayway.jsonpath.JsonPath;
import com.tarkev.ordermanagement.ApiIntegrationTest;
import com.tarkev.ordermanagement.payment.application.PaymentResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.http.MediaType.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class OrderApiIntegrationTest extends ApiIntegrationTest {

    static final String KEYBOARD = "9ed4c9a9-8761-4e4f-9f50-aef83f14c13d";

    @BeforeEach
    void givenKeyboardInStock() {
        givenProduct(KEYBOARD, 8990, true, 10);
    }

    @Test
    void createsOrderWithServerPricesAndConsumesInventory() throws Exception {
        MockHttpServletResponse response =
                postOrder("customer-123", orderOf(KEYBOARD, 2))
                        .andExpect(status().isCreated())
                        .andExpect(content().contentType(APPLICATION_JSON))
                        .andExpect(jsonPath("$.status").value("UNPAID"))
                        .andExpect(jsonPath("$.items[0].unitPriceCents")
                                .value(8990))
                        .andExpect(jsonPath("$.totalCents").value(17980))
                        .andExpect(jsonPath("$.customerId").doesNotExist())
                        .andReturn().getResponse();

        String id = JsonPath.read(response.getContentAsString(), "$.id");
        assertThat(response.getHeader("Location"))
                .isEqualTo("/api/v1/orders/" + id);
        assertThat(availableQuantity(KEYBOARD)).isEqualTo(8);
    }
}
