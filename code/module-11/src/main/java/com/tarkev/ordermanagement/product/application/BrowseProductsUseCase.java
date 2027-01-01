package com.tarkev.ordermanagement.product.application;

import com.tarkev.ordermanagement.shared.application.PageQuery;
import com.tarkev.ordermanagement.shared.application.PageResult;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class BrowseProductsUseCase {

    private final ProductRepository productRepository;

    public BrowseProductsUseCase(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public PageResult<ProductSummary> execute(PageQuery pageQuery) {
        return productRepository.findOrderable(pageQuery);
    }
}
