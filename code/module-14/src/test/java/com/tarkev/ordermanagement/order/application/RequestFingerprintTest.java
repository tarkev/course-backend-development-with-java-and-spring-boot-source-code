package com.tarkev.ordermanagement.order.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.tarkev.ordermanagement.product.domain.ProductId;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RequestFingerprintTest {

    static final ProductId KEYBOARD = new ProductId(
            UUID.fromString("9ed4c9a9-8761-4e4f-9f50-aef83f14c13d"));
    static final ProductId MOUSE = new ProductId(
            UUID.fromString("1b7e6d3c-2f4a-4b8e-9c1d-5e6f7a8b9c0d"));

    @Test
    void ignoresItemOrder() {
        assertThat(fingerprint(item(KEYBOARD, 1), item(MOUSE, 2)))
                .isEqualTo(fingerprint(item(MOUSE, 2), item(KEYBOARD, 1)));
    }

    @Test
    void changesWithQuantity() {
        assertThat(fingerprint(item(KEYBOARD, 1)))
                .isNotEqualTo(fingerprint(item(KEYBOARD, 2)));
    }

    @Test
    void changesWithProduct() {
        assertThat(fingerprint(item(KEYBOARD, 1)))
                .isNotEqualTo(fingerprint(item(MOUSE, 1)));
    }

    private static RequestFingerprint fingerprint(
            CreateOrderCommand.Item... items) {
        return RequestFingerprint.of(List.of(items));
    }

    private static CreateOrderCommand.Item item(ProductId productId, int quantity) {
        return new CreateOrderCommand.Item(productId, quantity);
    }
}
