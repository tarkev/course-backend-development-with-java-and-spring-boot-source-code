package com.tarkev.ordermanagement.order.api;

import com.tarkev.ordermanagement.order.application.GetOrderForAdminUseCase;
import com.tarkev.ordermanagement.order.domain.OrderId;
import com.tarkev.ordermanagement.shared.api.error.ApiProblem;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/orders")
public class AdminOrderHandler {

    private final GetOrderForAdminUseCase getOrderForAdmin;

    public AdminOrderHandler(GetOrderForAdminUseCase getOrderForAdmin) {
        this.getOrderForAdmin = getOrderForAdmin;
    }

    @Operation(operationId = "getOrderForAdmin",
            summary = "Read any order (administrators)")
    @ApiResponse(responseCode = "200", description = "The order")
    @ApiResponse(responseCode = "404", description = "ORDER_NOT_FOUND",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = ApiProblem.class)))
    @GetMapping("/{orderId}")
    public OrderResponse get(
            @Parameter(schema = @Schema(format = "uuid"))
            @PathVariable String orderId) {
        return OrderResponse.from(
                getOrderForAdmin.execute(toOrderId(orderId)));
    }

    private OrderId toOrderId(String raw) {
        try {
            return new OrderId(UUID.fromString(raw));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Malformed order ID", exception);
        }
    }
}
