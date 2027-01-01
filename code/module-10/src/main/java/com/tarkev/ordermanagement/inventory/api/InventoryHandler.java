package com.tarkev.ordermanagement.inventory.api;

import com.tarkev.ordermanagement.inventory.application.*;
import com.tarkev.ordermanagement.inventory.domain.Inventory;
import com.tarkev.ordermanagement.product.domain.ProductId;
import com.tarkev.ordermanagement.shared.api.PageResponse;
import com.tarkev.ordermanagement.shared.application.PageQuery;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryHandler {

    private final SetInventoryUseCase setInventoryUseCase;
    private final GetInventoryUseCase getInventoryUseCase;
    private final ListInventoryUseCase listInventoryUseCase;

    public InventoryHandler(SetInventoryUseCase setInventoryUseCase,
            GetInventoryUseCase getInventoryUseCase,
            ListInventoryUseCase listInventoryUseCase) {
        this.setInventoryUseCase = setInventoryUseCase;
        this.getInventoryUseCase = getInventoryUseCase;
        this.listInventoryUseCase = listInventoryUseCase;
    }

    @GetMapping
    public PageResponse<InventoryResponse> listInventory(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return PageResponse.from(
                listInventoryUseCase.execute(new PageQuery(page, size)),
                InventoryResponse::from);
    }

    @GetMapping("/{productId}")
    public InventoryResponse getInventory(@PathVariable String productId) {
        Inventory inventory =
                getInventoryUseCase.execute(toProductId(productId));
        return InventoryResponse.from(inventory);
    }

    @PutMapping("/{productId}")
    public InventoryResponse setInventory(@PathVariable String productId,
            @Valid @RequestBody SetInventoryRequest request) {
        Inventory inventory = setInventoryUseCase.execute(
                new SetInventoryCommand(toProductId(productId),
                        request.availableQuantity()));
        return InventoryResponse.from(inventory);
    }

    private ProductId toProductId(String rawProductId) {
        try {
            return new ProductId(UUID.fromString(rawProductId));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Malformed product ID", exception);
        }
    }
}
