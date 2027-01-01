package com.tarkev.ordermanagement.product.api;

import com.tarkev.ordermanagement.product.domain.Product;

public record ProductResponse(
        String id, String name, long priceCents, boolean active) {

    public static ProductResponse from(Product product) {
        return new ProductResponse(product.id().value().toString(),
                product.name(), product.priceCents(), product.isActive());
    }
}
