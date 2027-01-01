package com.tarkev.ordermanagement.product.domain;

import java.util.Objects;

public final class Product {

    private final ProductId id;
    private String name;
    private long priceCents;
    private boolean active;

    private Product(ProductId id, String name, long priceCents, boolean active) {
        this.id = Objects.requireNonNull(id, "Product ID is required");
        this.name = requireName(name);
        this.priceCents = requireValidPrice(priceCents);
        this.active = active;
    }

    public static Product create(ProductId id, String name, long priceCents) {
        return new Product(id, name, priceCents, true);
    }

    public static Product reconstitute(
            ProductId id, String name, long priceCents, boolean active) {
        return new Product(id, name, priceCents, active);
    }

    public ProductId id() {
        return id;
    }

    public String name() {
        return name;
    }

    public long priceCents() {
        return priceCents;
    }

    public boolean isActive() {
        return active;
    }

    public void rename(String newName) {
        this.name = requireName(newName);
    }

    public void changePrice(long newPriceCents) {
        this.priceCents = requireValidPrice(newPriceCents);
    }

    public void deactivate() {
        this.active = false;
    }

    private static String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Product name is required.");
        }
        return name;
    }

    private static long requireValidPrice(long priceCents) {
        if (priceCents < 0) {
            throw new IllegalArgumentException("Product price cannot be negative.");
        }
        return priceCents;
    }
}
