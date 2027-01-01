package com.tarkev.ordermanagement.inventory.domain;

import com.tarkev.ordermanagement.product.domain.ProductId;
import java.util.Objects;

public final class Inventory {

    private final ProductId productId;
    private int availableQuantity;

    private Inventory(ProductId productId, int availableQuantity) {
        this.productId = Objects.requireNonNull(productId, "productId");
        this.availableQuantity = requireNotNegative(availableQuantity);
    }

    public static Inventory create(ProductId productId, int quantity) {
        return new Inventory(productId, quantity);
    }

    public void setAvailableQuantity(int quantity) {
        this.availableQuantity = requireNotNegative(quantity);
    }

    public void increase(int amount) {
        requirePositive(amount);
        availableQuantity = Math.addExact(availableQuantity, amount);
    }

    public void decrease(int amount) {
        requirePositive(amount);
        if (amount > availableQuantity) {
            throw new InsufficientInventory();
        }
        availableQuantity -= amount;
    }

    public ProductId productId() { return productId; }

    public int availableQuantity() { return availableQuantity; }

    private static int requireNotNegative(int quantity) {
        if (quantity < 0) {
            throw new IllegalArgumentException(
                    "Available quantity cannot be negative.");
        }
        return quantity;
    }

    private static void requirePositive(int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Amount must be positive.");
        }
    }
}
