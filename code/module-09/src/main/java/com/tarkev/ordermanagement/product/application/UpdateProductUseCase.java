package com.tarkev.ordermanagement.product.application;

import com.tarkev.ordermanagement.product.domain.Product;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class UpdateProductUseCase {

    private final ProductRepository productRepository;

    public UpdateProductUseCase(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional
    public Product execute(UpdateProductCommand command) {
        Product product = productRepository.findById(command.productId())
                .orElseThrow(ProductNotFound::new);

        boolean changed = false;
        if (command.name() != null) {
            product.rename(command.name());
            changed = true;
        }
        if (command.priceCents() != null) {
            product.changePrice(command.priceCents());
            changed = true;
        }

        if (changed) {
            productRepository.save(product);
        }
        return product;
    }
}
