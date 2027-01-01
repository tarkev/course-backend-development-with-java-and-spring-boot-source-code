package com.tarkev.ordermanagement.product.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.tarkev.ordermanagement.product.domain.Product;
import com.tarkev.ordermanagement.product.domain.ProductId;
import org.junit.jupiter.api.Test;

class UpdateProductUseCaseTest {

    private final InMemoryProductRepository repository =
            new InMemoryProductRepository();
    private final UpdateProductUseCase useCase =
            new UpdateProductUseCase(repository);
    private final Product product =
            Product.create(ProductId.newId(), "Keyboard", 8990);

    UpdateProductUseCaseTest() {
        repository.save(product);
    }

    @Test
    void updatesNameAndKeepsOmittedPrice() {
        Product updated = useCase.execute(new UpdateProductCommand(
                product.id(), "Mechanical Keyboard", null));

        assertEquals("Mechanical Keyboard", updated.name());
        assertEquals(8990, updated.priceCents());
    }

    @Test
    void updatingInactiveProductDoesNotReactivateIt() {
        product.deactivate();

        Product updated = useCase.execute(
                new UpdateProductCommand(product.id(), null, 9990L));

        assertEquals(9990, updated.priceCents());
        assertFalse(updated.isActive());
    }

    @Test
    void unknownProductIsNotFound() {
        assertThrows(ProductNotFound.class, () -> useCase.execute(
                new UpdateProductCommand(ProductId.newId(), "Name", null)));
    }
}
