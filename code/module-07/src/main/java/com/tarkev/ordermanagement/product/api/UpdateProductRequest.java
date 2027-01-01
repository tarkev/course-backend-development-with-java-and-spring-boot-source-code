package com.tarkev.ordermanagement.product.api;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;

public record UpdateProductRequest(
        @Pattern(regexp = "(?s).*\\S.*", message = "Name must not be blank.")
        String name,

        @PositiveOrZero(message = "Price must not be negative.")
        Long priceCents) {
}
