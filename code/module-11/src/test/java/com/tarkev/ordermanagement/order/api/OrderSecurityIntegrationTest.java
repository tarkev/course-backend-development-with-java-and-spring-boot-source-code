package com.tarkev.ordermanagement.order.api;

import com.tarkev.ordermanagement.ApiIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class OrderSecurityIntegrationTest extends ApiIntegrationTest {

    static final String KEYBOARD = "9ed4c9a9-8761-4e4f-9f50-aef83f14c13d";
    static final String NO_SUCH_ORDER = "36a25516-2af2-4644-b55d-d0cabf389c9e";

    @Autowired
    JsonMapper jsonMapper;

    @BeforeEach
    void givenKeyboardInStock() {
        givenProduct(KEYBOARD, 8990, true, 10);
    }

    @Test
    void rejectsRequestWithoutToken() throws Exception {
        mvc.perform(get("/api/v1/orders"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate",
                        startsWith("Bearer")))
                .andExpect(content().contentType(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"))
                .andExpect(jsonPath("$.instance").value("/api/v1/orders"));
    }
}
