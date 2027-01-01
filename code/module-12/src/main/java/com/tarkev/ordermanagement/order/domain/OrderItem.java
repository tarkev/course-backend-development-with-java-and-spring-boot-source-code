package com.tarkev.ordermanagement.order.domain;

import com.tarkev.ordermanagement.product.domain.ProductId;
import java.util.Objects;

public record OrderItem(
        ProductId productId, int quantity, long unitPriceCents) {

    public OrderItem {
        Objects.requireNonNull(productId, "Product ID is required.");
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive.");
        }
        if (unitPriceCents < 0) {
            throw new IllegalArgumentException(
                    "Unit price cannot be negative.");
        }
    }

    public long totalCents() {
        return Math.multiplyExact(unitPriceCents, quantity);
    }
}
