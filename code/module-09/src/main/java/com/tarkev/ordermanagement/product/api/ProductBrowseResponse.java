package com.tarkev.ordermanagement.product.api;

import com.tarkev.ordermanagement.product.application.ProductSummary;

public record ProductBrowseResponse(String id, String name, long priceCents) {

    public static ProductBrowseResponse from(ProductSummary product) {
        return new ProductBrowseResponse(product.id().value().toString(),
                product.name(), product.priceCents());
    }
}
