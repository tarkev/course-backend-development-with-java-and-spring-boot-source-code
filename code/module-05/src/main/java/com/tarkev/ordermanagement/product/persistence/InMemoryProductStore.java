package com.tarkev.ordermanagement.product.persistence;

import com.tarkev.ordermanagement.product.application.ProductRepository;
import com.tarkev.ordermanagement.product.domain.Product;
import com.tarkev.ordermanagement.product.domain.ProductId;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

@Component
public class InMemoryProductStore implements ProductRepository {

    private final Map<ProductId, Product> products = new ConcurrentHashMap<>();

    @Override
    public Optional<Product> findById(ProductId productId) {
        return Optional.ofNullable(products.get(productId));
    }

    @Override
    public void save(Product product) {
        products.put(product.id(), product);
    }
}
