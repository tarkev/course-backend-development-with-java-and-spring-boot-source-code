package com.tarkev.ordermanagement.inventory.application;

import com.tarkev.ordermanagement.inventory.domain.Inventory;
import com.tarkev.ordermanagement.product.domain.ProductId;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class GetInventoryUseCase {

    private final InventoryRepository inventoryRepository;

    public GetInventoryUseCase(InventoryRepository inventoryRepository) {
        this.inventoryRepository = inventoryRepository;
    }

    @Transactional(readOnly = true)
    public Inventory execute(ProductId productId) {
        return inventoryRepository.findByProductId(productId)
                .orElseThrow(InventoryNotFound::new);
    }
}
