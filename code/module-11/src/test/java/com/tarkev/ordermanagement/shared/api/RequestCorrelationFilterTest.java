package com.tarkev.ordermanagement.shared.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestCorrelationFilterTest {

    static final String VALID_ID = "6c94ac69-3262-420d-8ef6-e06238e7dcab";

    private final RequestCorrelationFilter filter =
            new RequestCorrelationFilter();

    @Test
    void keepsValidIdInMdcDuringRequestAndRemovesItAfterwards()
            throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> seenDownstream = new AtomicReference<>();

        filter.doFilter(requestWithId(VALID_ID), response, (req, res) ->
                seenDownstream.set(MDC.get(RequestCorrelation.MDC_KEY)));

        assertThat(seenDownstream).hasValue(VALID_ID);
        assertThat(response.getHeader(RequestCorrelation.HEADER_NAME))
                .isEqualTo(VALID_ID);
        assertThat(MDC.get(RequestCorrelation.MDC_KEY)).isNull();
    }

    @Test
    void removesIdEvenWhenDownstreamFails() {
        assertThatThrownBy(() -> filter.doFilter(requestWithId(VALID_ID),
                new MockHttpServletResponse(), (req, res) -> {
                    throw new IllegalStateException("boom");
                })).isInstanceOf(IllegalStateException.class);

        assertThat(MDC.get(RequestCorrelation.MDC_KEY)).isNull();
    }

    private static MockHttpServletRequest requestWithId(String id) {
        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", "/api/v1/products");
        request.addHeader(RequestCorrelation.HEADER_NAME, id);
        return request;
    }
}
