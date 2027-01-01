package com.tarkev.ordermanagement.product.persistence;

import com.tarkev.ordermanagement.product.application.ProductRepository;
import com.tarkev.ordermanagement.product.application.ProductSummary;
import com.tarkev.ordermanagement.product.domain.Product;
import com.tarkev.ordermanagement.product.domain.ProductId;
import com.tarkev.ordermanagement.shared.application.PageQuery;
import com.tarkev.ordermanagement.shared.application.PageResult;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class JpaProductRepository implements ProductRepository {

    private final ProductJpaRepository repository;
    private final EntityManager entityManager;

    public JpaProductRepository(
            ProductJpaRepository repository, EntityManager entityManager) {
        this.repository = repository;
        this.entityManager = entityManager;
    }

    @Override
    public void save(Product product) {
        ProductEntity existing =
                entityManager.find(ProductEntity.class, product.id().value());
        if (existing == null) {
            entityManager.persist(toEntity(product));
        } else {
            existing.setName(product.name());
            existing.setPriceCents(product.priceCents());
            existing.setActive(product.isActive());
        }
    }

    @Override
    public Optional<Product> findById(ProductId productId) {
        return repository.findById(productId.value()).map(this::toDomain);
    }

    @Override
    public PageResult<ProductSummary> findOrderable(PageQuery pageQuery) {
        Page<ProductBrowseRow> page = repository.findOrderable(
                PageRequest.of(pageQuery.page(), pageQuery.size()));
        return new PageResult<>(
                page.getContent().stream().map(this::toSummary).toList(),
                page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }

    private ProductSummary toSummary(ProductBrowseRow row) {
        return new ProductSummary(new ProductId(row.getId()),
                row.getName(), row.getPriceCents());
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
