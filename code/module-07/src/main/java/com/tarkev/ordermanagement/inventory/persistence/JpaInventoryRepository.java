package com.tarkev.ordermanagement.inventory.persistence;

import com.tarkev.ordermanagement.inventory.application.InventoryRepository;
import com.tarkev.ordermanagement.inventory.application.InventorySummary;
import com.tarkev.ordermanagement.inventory.domain.Inventory;
import com.tarkev.ordermanagement.product.domain.ProductId;
import com.tarkev.ordermanagement.shared.application.PageQuery;
import com.tarkev.ordermanagement.shared.application.PageResult;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class JpaInventoryRepository implements InventoryRepository {

    private static final Sort LIST_ORDER = Sort.by("productId");

    private final InventoryJpaRepository repository;
    private final EntityManager entityManager;

    public JpaInventoryRepository(
            InventoryJpaRepository repository, EntityManager entityManager) {
        this.repository = repository;
        this.entityManager = entityManager;
    }

    @Override
    public Optional<Inventory> findByProductId(ProductId productId) {
        return repository.findById(productId.value()).map(this::toDomain);
    }

    @Override
    public void save(Inventory inventory) {
        InventoryEntity entity = entityManager.find(
                InventoryEntity.class, inventory.productId().value());
        if (entity == null) {
            entityManager.persist(new InventoryEntity(
                    inventory.productId().value(), inventory.availableQuantity()));
            return;
        }
        entity.setAvailableQuantity(inventory.availableQuantity());
    }

    @Override
    public PageResult<InventorySummary> findPage(PageQuery pageQuery) {
        Page<InventoryEntity> page = repository.findAll(PageRequest.of(
                pageQuery.page(), pageQuery.size(), LIST_ORDER));
        return new PageResult<>(
                page.getContent().stream().map(this::toSummary).toList(),
                page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }

    @Override
    public boolean consumeIfAvailable(ProductId productId, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        int updatedRows = repository.consumeIfAvailable(productId.value(), quantity);
        return updatedRows == 1;
    }

    @Override
    public void restore(ProductId productId, int quantity) {
        if (repository.restore(productId.value(), quantity) != 1) {
            throw new IllegalStateException(
                    "Inventory missing for Product " + productId.value());
        }
    }

    private Inventory toDomain(InventoryEntity entity) {
        return Inventory.create(new ProductId(entity.getProductId()),
                entity.getAvailableQuantity());
    }

    private InventorySummary toSummary(InventoryEntity entity) {
        return new InventorySummary(new ProductId(entity.getProductId()),
                entity.getAvailableQuantity());
    }
}
