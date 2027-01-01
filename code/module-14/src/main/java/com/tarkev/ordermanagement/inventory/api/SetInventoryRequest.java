package com.tarkev.ordermanagement.inventory.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record SetInventoryRequest(
        @NotNull(message = "Available quantity is required.")
        @PositiveOrZero(message =
                "Available quantity must be greater than or equal to 0.")
        Integer availableQuantity) {
}
