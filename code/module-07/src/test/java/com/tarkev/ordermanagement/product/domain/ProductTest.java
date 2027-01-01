package com.tarkev.ordermanagement.product.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ProductTest {

    @Test
    void productCannotHaveNegativePrice() {
        assertThrows(IllegalArgumentException.class,
                () -> Product.create(ProductId.newId(), "Keyboard", -1));
    }

    @Test
    void productCanHaveZeroPrice() {
        Product product = Product.create(ProductId.newId(), "Free Guide", 0);

        assertEquals(0, product.priceCents());
    }

    @Test
    void changesProductPrice() {
        Product product = Product.create(ProductId.newId(), "Keyboard", 10000);

        product.changePrice(9000);

        assertEquals(9000, product.priceCents());
    }

    @Test
    void repeatedDeactivationIsHarmless() {
        Product product = Product.create(ProductId.newId(), "Keyboard", 10000);

        product.deactivate();
        product.deactivate();

        assertFalse(product.isActive());
    }

    @Test
    void inactiveProductCanBeRenamed() {
        Product product = Product.create(ProductId.newId(), "Keyboard", 10000);
        product.deactivate();

        product.rename("Mechanical Keyboard");

        assertEquals("Mechanical Keyboard", product.name());
        assertFalse(product.isActive());
    }
}
