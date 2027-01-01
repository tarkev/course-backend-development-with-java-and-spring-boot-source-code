package com.tarkev.ordermanagement.inventory.api;

import com.tarkev.ordermanagement.inventory.application.InventorySummary;
import com.tarkev.ordermanagement.inventory.domain.Inventory;
import com.tarkev.ordermanagement.product.domain.ProductId;

public record InventoryResponse(String productId, int availableQuantity) {

    public static InventoryResponse from(Inventory inventory) {
        return of(inventory.productId(), inventory.availableQuantity());
    }

    public static InventoryResponse from(InventorySummary summary) {
        return of(summary.productId(), summary.availableQuantity());
    }

    private static InventoryResponse of(ProductId id, int quantity) {
        return new InventoryResponse(id.value().toString(), quantity);
    }
}
