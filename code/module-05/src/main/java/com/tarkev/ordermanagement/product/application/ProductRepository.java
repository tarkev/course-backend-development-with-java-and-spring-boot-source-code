package com.tarkev.ordermanagement.product.application;

import com.tarkev.ordermanagement.product.domain.Product;
import com.tarkev.ordermanagement.product.domain.ProductId;
import java.util.Optional;

public interface ProductRepository {

    Optional<Product> findById(ProductId productId);

    void save(Product product);
}
