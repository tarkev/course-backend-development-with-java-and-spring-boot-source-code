package com.tarkev.ordermanagement.inventory.application;

import com.tarkev.ordermanagement.product.domain.ProductId;

public record InventorySummary(ProductId productId, int availableQuantity) {
}
