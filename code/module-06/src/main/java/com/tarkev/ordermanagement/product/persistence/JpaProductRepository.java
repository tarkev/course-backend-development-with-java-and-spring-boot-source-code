package com.tarkev.ordermanagement.product.persistence;

import com.tarkev.ordermanagement.product.application.ProductRepository;
import com.tarkev.ordermanagement.product.domain.Product;
import com.tarkev.ordermanagement.product.domain.ProductId;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaProductRepository implements ProductRepository {

    private final ProductJpaRepository repository;

    public JpaProductRepository(ProductJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public void save(Product product) {
        repository.save(toEntity(product));
    }

    @Override
    public Optional<Product> findById(ProductId productId) {
        return repository.findById(productId.value()).map(this::toDomain);
    }

    private ProductEntity toEntity(Product product) {
        return new ProductEntity(product.id().value(), product.name(),
                product.priceCents(), product.isActive());
    }

    private Product toDomain(ProductEntity entity) {
        return Product.reconstitute(new ProductId(entity.getId()),
                entity.getName(), entity.getPriceCents(), entity.isActive());
    }
}
