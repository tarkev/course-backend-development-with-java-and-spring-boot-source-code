package com.tarkev.ordermanagement.inventory.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.UUID;

interface InventoryJpaRepository extends JpaRepository<InventoryEntity, UUID> {

    @Modifying
    @Query(value = """
            UPDATE inventory
            SET available_quantity = available_quantity - :quantity
            WHERE product_id = :productId
              AND available_quantity >= :quantity
            """, nativeQuery = true)
    int consumeIfAvailable(UUID productId, int quantity);

    @Modifying
    @Query(value = """
            UPDATE inventory
            SET available_quantity = available_quantity + :quantity
            WHERE product_id = :productId
            """, nativeQuery = true)
    int restore(UUID productId, int quantity);
}
