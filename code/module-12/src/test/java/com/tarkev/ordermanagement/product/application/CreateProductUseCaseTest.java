package com.tarkev.ordermanagement.product.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tarkev.ordermanagement.product.domain.Product;
import org.junit.jupiter.api.Test;

class CreateProductUseCaseTest {

    private final InMemoryProductRepository repository =
            new InMemoryProductRepository();
    private final CreateProductUseCase useCase =
            new CreateProductUseCase(repository);

    @Test
    void createsAndPersistsProduct() {
        Product product = useCase.execute(
                new CreateProductCommand("Mechanical Keyboard", 8990));

        assertEquals("Mechanical Keyboard", product.name());
        assertEquals(8990, product.priceCents());
        assertTrue(product.isActive());
        assertSame(product, repository.findById(product.id()).orElseThrow());
    }
}
