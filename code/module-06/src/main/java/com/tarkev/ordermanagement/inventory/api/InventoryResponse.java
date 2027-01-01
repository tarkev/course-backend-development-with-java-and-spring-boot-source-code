package com.tarkev.ordermanagement.inventory.api;

import com.tarkev.ordermanagement.inventory.domain.Inventory;

public record InventoryResponse(String productId, int availableQuantity) {

    public static InventoryResponse from(Inventory inventory) {
        return new InventoryResponse(
                inventory.productId().value().toString(),
                inventory.availableQuantity());
    }
}
