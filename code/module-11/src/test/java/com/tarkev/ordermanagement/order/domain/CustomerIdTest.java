package com.tarkev.ordermanagement.order.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class CustomerIdTest {

    @Test
    void acceptsAnyStableNonBlankSubject() {
        CustomerId customerId = new CustomerId("auth0|customer-123");

        assertEquals("auth0|customer-123", customerId.value());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void rejectsMissingSubject(String value) {
        assertThrows(IllegalArgumentException.class,
                () -> new CustomerId(value));
    }
}
