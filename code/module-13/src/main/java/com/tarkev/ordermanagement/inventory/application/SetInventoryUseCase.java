package com.tarkev.ordermanagement.inventory.application;

import com.tarkev.ordermanagement.inventory.domain.Inventory;
import com.tarkev.ordermanagement.product.application.ProductNotFound;
import com.tarkev.ordermanagement.product.application.ProductRepository;
import com.tarkev.ordermanagement.product.domain.ProductId;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class SetInventoryUseCase {

    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;

    public SetInventoryUseCase(ProductRepository productRepository,
            InventoryRepository inventoryRepository) {
        this.productRepository = productRepository;
        this.inventoryRepository = inventoryRepository;
    }

    @Transactional
    public Inventory execute(SetInventoryCommand command) {
        ProductId productId = command.productId();
        if (productRepository.findById(productId).isEmpty()) {
            throw new ProductNotFound();
        }

        Inventory inventory = inventoryRepository.findByProductId(productId)
                .orElseGet(() -> Inventory.create(productId, 0));
        inventory.setAvailableQuantity(command.availableQuantity());
        inventoryRepository.save(inventory);
        return inventory;
    }
}
