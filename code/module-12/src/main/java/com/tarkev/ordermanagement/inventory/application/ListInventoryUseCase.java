package com.tarkev.ordermanagement.inventory.application;

import com.tarkev.ordermanagement.shared.application.PageQuery;
import com.tarkev.ordermanagement.shared.application.PageResult;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ListInventoryUseCase {

    private final InventoryRepository inventoryRepository;

    public ListInventoryUseCase(InventoryRepository inventoryRepository) {
        this.inventoryRepository = inventoryRepository;
    }

    @Transactional(readOnly = true)
    public PageResult<InventorySummary> execute(PageQuery pageQuery) {
        return inventoryRepository.findPage(pageQuery);
    }
}
