package com.tarkev.ordermanagement.product.api;

import com.tarkev.ordermanagement.product.application.BrowseProductsUseCase;
import com.tarkev.ordermanagement.product.application.CreateProductCommand;
import com.tarkev.ordermanagement.product.application.CreateProductUseCase;
import com.tarkev.ordermanagement.product.application.DeactivateProductUseCase;
import com.tarkev.ordermanagement.product.application.GetProductUseCase;
import com.tarkev.ordermanagement.product.application.ProductSummary;
import com.tarkev.ordermanagement.product.application.UpdateProductCommand;
import com.tarkev.ordermanagement.product.application.UpdateProductUseCase;
import com.tarkev.ordermanagement.product.domain.Product;
import com.tarkev.ordermanagement.product.domain.ProductId;
import com.tarkev.ordermanagement.shared.api.PageResponse;
import com.tarkev.ordermanagement.shared.application.PageQuery;
import com.tarkev.ordermanagement.shared.application.PageResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/products")
public class ProductHandler {

    private final BrowseProductsUseCase browseProducts;
    private final CreateProductUseCase createProduct;
    private final UpdateProductUseCase updateProduct;
    private final DeactivateProductUseCase deactivateProduct;
    private final GetProductUseCase getProduct;

    public ProductHandler(BrowseProductsUseCase browseProducts,
            GetProductUseCase getProduct,
            CreateProductUseCase createProduct,
            UpdateProductUseCase updateProduct,
            DeactivateProductUseCase deactivateProduct) {
        this.browseProducts = browseProducts;
        this.getProduct = getProduct;
        this.createProduct = createProduct;
        this.updateProduct = updateProduct;
        this.deactivateProduct = deactivateProduct;
    }

    @GetMapping
    public PageResponse<ProductBrowseResponse> browse(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        PageResult<ProductSummary> result =
                browseProducts.execute(new PageQuery(page, size));
        return PageResponse.from(result, ProductBrowseResponse::from);
    }

    @PostMapping
    public ResponseEntity<ProductResponse> create(
            @Valid @RequestBody CreateProductRequest request) {
        Product product = createProduct.execute(new CreateProductCommand(
                request.name(), request.priceCents()));
        URI location = URI.create("/api/v1/products/" + product.id().value());
        return ResponseEntity.created(location)
                .body(ProductResponse.from(product));
    }

    @PatchMapping("/{productId}")
    public ProductResponse update(@PathVariable String productId,
            @Valid @RequestBody UpdateProductRequest request) {
        Product product = updateProduct.execute(new UpdateProductCommand(
                toProductId(productId), request.name(), request.priceCents()));
        return ProductResponse.from(product);
    }

    @PostMapping("/{productId}/deactivate")
    public ProductResponse deactivate(@PathVariable String productId) {
        return ProductResponse.from(
                deactivateProduct.execute(toProductId(productId)));
    }

    private ProductId toProductId(String rawProductId) {
        try {
            return new ProductId(UUID.fromString(rawProductId));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Malformed product ID", exception);
        }
    }

    @GetMapping("/{productId}")
    public ProductBrowseResponse get(@PathVariable String productId) {
        return ProductBrowseResponse.from(
                getProduct.execute(toProductId(productId)));
    }
}
