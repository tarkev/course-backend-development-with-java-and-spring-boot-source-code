package com.tarkev.ordermanagement.product.application;

import com.tarkev.ordermanagement.product.domain.Product;
import com.tarkev.ordermanagement.product.domain.ProductId;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class GetProductUseCase {

    private final ProductRepository productRepository;

    public GetProductUseCase(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public ProductSummary execute(ProductId productId) {
        return productRepository.findById(productId)
                .filter(Product::isActive)
                .map(product -> new ProductSummary(
                        product.id(), product.name(), product.priceCents()))
                .orElseThrow(ProductNotFound::new);
    }
}
