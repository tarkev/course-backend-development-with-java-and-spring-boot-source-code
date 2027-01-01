package com.tarkev.ordermanagement.inventory.application;

import com.tarkev.ordermanagement.inventory.domain.Inventory;
import com.tarkev.ordermanagement.product.domain.ProductId;
import com.tarkev.ordermanagement.shared.application.PageQuery;
import com.tarkev.ordermanagement.shared.application.PageResult;

import java.util.Optional;

public interface InventoryRepository {

    Optional<Inventory> findByProductId(ProductId productId);

    void save(Inventory inventory);

    PageResult<InventorySummary> findPage(PageQuery pageQuery);

    boolean consumeIfAvailable(ProductId productId, int quantity);

    void restore(ProductId productId, int quantity);
}
