package com.tarkev.ordermanagement.inventory.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.tarkev.ordermanagement.product.domain.ProductId;
import org.junit.jupiter.api.Test;

class InventoryTest {

    private static Inventory inventoryWith(int quantity) {
        return Inventory.create(ProductId.newId(), quantity);
    }

    @Test
    void zeroQuantityIsValid() {
        assertEquals(0, inventoryWith(0).availableQuantity());
    }

    @Test
    void negativeQuantityIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> inventoryWith(-1));
    }

    @Test
    void decreasesAvailableQuantity() {
        Inventory inventory = inventoryWith(10);

        inventory.decrease(3);

        assertEquals(7, inventory.availableQuantity());
    }

    @Test
    void cannotDecreaseBelowZero() {
        Inventory inventory = inventoryWith(2);

        assertThrows(InsufficientInventory.class,
                () -> inventory.decrease(3));
        assertEquals(2, inventory.availableQuantity());
    }

    @Test
    void amountsMustBePositive() {
        Inventory inventory = inventoryWith(5);

        assertThrows(IllegalArgumentException.class,
                () -> inventory.decrease(0));
        assertThrows(IllegalArgumentException.class,
                () -> inventory.increase(-2));
        assertEquals(5, inventory.availableQuantity());
    }

    @Test
    void increasesAvailableQuantity() {
        Inventory inventory = inventoryWith(5);

        inventory.increase(2);

        assertEquals(7, inventory.availableQuantity());
    }

    @Test
    void setsAvailableQuantity() {
        Inventory inventory = inventoryWith(5);

        inventory.setAvailableQuantity(20);

        assertEquals(20, inventory.availableQuantity());
    }

    @Test
    void cannotSetNegativeQuantity() {
        Inventory inventory = inventoryWith(5);

        assertThrows(IllegalArgumentException.class,
                () -> inventory.setAvailableQuantity(-1));
        assertEquals(5, inventory.availableQuantity());
    }
}
