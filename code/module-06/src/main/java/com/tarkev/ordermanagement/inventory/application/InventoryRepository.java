package com.tarkev.ordermanagement.inventory.application;

import com.tarkev.ordermanagement.inventory.domain.Inventory;
import com.tarkev.ordermanagement.product.domain.ProductId;

import java.util.Optional;

public interface InventoryRepository {

    Optional<Inventory> findByProductId(ProductId productId);

    void save(Inventory inventory);

    boolean consumeIfAvailable(ProductId productId, int quantity);

    void restore(ProductId productId, int quantity);
}
