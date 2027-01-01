package com.tarkev.ordermanagement.product.application;

import com.tarkev.ordermanagement.product.domain.ProductId;

public record UpdateProductCommand(
        ProductId productId, String name, Long priceCents) {
}
