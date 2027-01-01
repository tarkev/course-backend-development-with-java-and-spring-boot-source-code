package com.tarkev.ordermanagement.product.application;

import com.tarkev.ordermanagement.product.domain.Product;
import com.tarkev.ordermanagement.product.domain.ProductId;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DeactivateProductUseCase {

    private final ProductRepository productRepository;

    public DeactivateProductUseCase(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional
    public Product execute(ProductId productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(ProductNotFound::new);
        product.deactivate();
        productRepository.save(product);
        return product;
    }
}
