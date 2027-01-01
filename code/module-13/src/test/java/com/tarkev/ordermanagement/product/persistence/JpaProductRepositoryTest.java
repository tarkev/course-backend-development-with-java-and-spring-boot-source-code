package com.tarkev.ordermanagement.product.persistence;

import static org.assertj.core.api.Assertions.*;

import com.tarkev.ordermanagement.TestcontainersConfiguration;
import com.tarkev.ordermanagement.inventory.persistence.InventoryEntity;
import com.tarkev.ordermanagement.product.application.ProductRepository;
import com.tarkev.ordermanagement.product.application.ProductSummary;
import com.tarkev.ordermanagement.product.domain.Product;
import com.tarkev.ordermanagement.product.domain.ProductId;
import com.tarkev.ordermanagement.shared.application.PageQuery;
import com.tarkev.ordermanagement.shared.application.PageResult;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import({TestcontainersConfiguration.class, JpaProductRepository.class})
class JpaProductRepositoryTest {

    @Autowired
    ProductRepository products;

    @Autowired
    TestEntityManager entityManager;

    @Test
    void savesAndReloadsProduct() {
        Product product =
                Product.create(ProductId.newId(), "Mechanical Keyboard", 8990);
        products.save(product);
        flushAndClear();

        Product reloaded = products.findById(product.id()).orElseThrow();

        assertThat(reloaded.id()).isEqualTo(product.id());
        assertThat(reloaded.name()).isEqualTo("Mechanical Keyboard");
        assertThat(reloaded.priceCents()).isEqualTo(8990);
        assertThat(reloaded.isActive()).isTrue();
    }

    @Test
    void databaseRejectsNegativePrice() {
        assertThatThrownBy(() -> entityManager.getEntityManager()
                .createNativeQuery("""
                        INSERT INTO products (id, name, price_cents, active)
                        VALUES (gen_random_uuid(), 'Invalid', -1, TRUE)
                        """)
                .executeUpdate())
                .hasMessageContaining("products_price_cents_non_negative");
    }

    @Test
    void browsesOnlyOrderableProductsByNameThenId() {
        ProductId keyboardB = product(id(2), "Keyboard", true, 5);
        ProductId adapter = product(id(3), "Adapter", true, 1);
        ProductId keyboardA = product(id(1), "Keyboard", true, 5);
        product(id(4), "Out of Stock", true, 0);
        product(id(5), "Inactive", false, 5);
        products.save(Product.create(new ProductId(id(6)), "No Inventory", 100));
        flushAndClear();

        PageResult<ProductSummary> page =
                products.findOrderable(new PageQuery(0, 10));

        assertThat(page.items()).extracting(ProductSummary::id)
                .containsExactly(adapter, keyboardA, keyboardB);
        assertThat(page.totalItems()).isEqualTo(3);
    }

    @Test
    void filtersBeforePaginating() {
        for (int i = 1; i <= 20; i++) {
            product(UUID.randomUUID(), "A" + i, false, 5);
        }
        for (int i = 1; i <= 5; i++) {
            product(UUID.randomUUID(), "Z" + i, true, 5);
        }
        flushAndClear();

        PageResult<ProductSummary> page =
                products.findOrderable(new PageQuery(1, 2));

        assertThat(page.items()).extracting(ProductSummary::name)
                .containsExactly("Z3", "Z4");
        assertThat(page.totalItems()).isEqualTo(5);
        assertThat(page.totalPages()).isEqualTo(3);
    }

    private ProductId product(UUID id, String name, boolean active,
            int quantity) {
        Product product = Product.create(new ProductId(id), name, 1000);
        if (!active) {
            product.deactivate();
        }
        products.save(product);
        entityManager.persist(new InventoryEntity(id, quantity));
        return product.id();
    }

    private static UUID id(int n) {
        return UUID.fromString("00000000-0000-0000-0000-00000000000" + n);
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
