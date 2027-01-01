package com.tarkev.ordermanagement.order.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.tarkev.ordermanagement.product.domain.ProductId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class OrderItemTest {

    private static final ProductId PRODUCT = ProductId.newId();

    @Test
    void calculatesLineTotal() {
        assertEquals(17980, new OrderItem(PRODUCT, 2, 8990).totalCents());
    }

    @Test
    void zeroUnitPriceIsValid() {
        assertEquals(0, new OrderItem(PRODUCT, 5, 0).totalCents());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void quantityMustBePositive(int quantity) {
        assertThrows(IllegalArgumentException.class,
                () -> new OrderItem(PRODUCT, quantity, 8990));
    }

    @Test
    void negativeUnitPriceIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new OrderItem(PRODUCT, 1, -1));
    }

    @Test
    void lineTotalFailsInsteadOfOverflowing() {
        OrderItem item = new OrderItem(PRODUCT, 2, Long.MAX_VALUE);

        assertThrows(ArithmeticException.class, item::totalCents);
    }
}
