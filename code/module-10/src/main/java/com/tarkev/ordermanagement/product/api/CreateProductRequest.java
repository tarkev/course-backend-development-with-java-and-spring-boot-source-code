package com.tarkev.ordermanagement.product.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record CreateProductRequest(
        @NotBlank(message = "Name is required.")
        String name,

        @NotNull(message = "Price is required.")
        @PositiveOrZero(message = "Price must not be negative.")
        Long priceCents) {
}
