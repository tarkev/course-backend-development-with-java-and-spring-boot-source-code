package com.tarkev.ordermanagement.order.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateOrderItemRequest(

        @Schema(format = "uuid",
                example = "59ba787c-6d83-4a21-9bae-19c3d0469bd5")
        @NotBlank
        String productId,

        @Schema(description = "Quantity of this Product requested in the Order")
        @NotNull
        @Positive
        Integer quantity) {
}
