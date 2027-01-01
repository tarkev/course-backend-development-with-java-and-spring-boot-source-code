package com.tarkev.ordermanagement.product.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.UUID;

interface ProductJpaRepository extends JpaRepository<ProductEntity, UUID> {

    interface ProductBrowseRow {
        UUID getId();
        String getName();
        long getPriceCents();
    }

    @Query(value = """
            select p.id as id, p.name as name, p.priceCents as priceCents
            from ProductEntity p
            join InventoryEntity i on i.productId = p.id
            where p.active = true and i.availableQuantity > 0
            """,
            countQuery = """
            select count(p) from ProductEntity p
            join InventoryEntity i on i.productId = p.id
            where p.active = true and i.availableQuantity > 0
            """)
    Page<ProductBrowseRow> findOrderable(Pageable pageable);
}
