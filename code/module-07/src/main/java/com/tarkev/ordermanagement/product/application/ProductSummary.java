package com.tarkev.ordermanagement.product.application;

import com.tarkev.ordermanagement.product.domain.ProductId;

public record ProductSummary(ProductId id, String name, long priceCents) {
}
