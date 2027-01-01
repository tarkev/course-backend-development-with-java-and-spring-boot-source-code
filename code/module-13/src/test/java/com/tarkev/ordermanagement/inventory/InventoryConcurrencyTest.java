package com.tarkev.ordermanagement.inventory;

import com.tarkev.ordermanagement.Race;
import com.tarkev.ordermanagement.TestcontainersConfiguration;
import com.tarkev.ordermanagement.inventory.application.InventoryRepository;
import com.tarkev.ordermanagement.inventory.domain.Inventory;
import com.tarkev.ordermanagement.product.application.ProductRepository;
import com.tarkev.ordermanagement.product.domain.Product;
import com.tarkev.ordermanagement.product.domain.ProductId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class InventoryConcurrencyTest {

    @Autowired ProductRepository productRepository;
    @Autowired InventoryRepository inventoryRepository;
    @Autowired TransactionTemplate transaction;

    @ParameterizedTest
    @CsvSource({"1, 1, 0", "5, 4, 1"})
    void onlyOneOfTwoCompetingConsumersWins(
            int stock, int wanted, int remaining) throws Exception {
        ProductId productId = productWithStock(stock);

        List<Object> outcomes = Race.run(
                () -> consume(productId, wanted),
                () -> consume(productId, wanted));

        assertThat(outcomes).containsExactlyInAnyOrder(true, false);
        assertThat(stockOf(productId)).isEqualTo(remaining);
    }

    @Test
    void twoConsumersThatBothFitBothSucceed() throws Exception {
        ProductId productId = productWithStock(10);

        List<Object> outcomes = Race.run(
                () -> consume(productId, 3),
                () -> consume(productId, 4));

        assertThat(outcomes).containsExactly(true, true);
        assertThat(stockOf(productId)).isEqualTo(3);
    }

    private boolean consume(ProductId productId, int quantity) {
        return transaction.execute(tx ->
                inventoryRepository.consumeIfAvailable(productId, quantity));
    }

    private ProductId productWithStock(int quantity) {
        ProductId productId = ProductId.newId();
        transaction.executeWithoutResult(tx -> {
            productRepository.save(
                    Product.create(productId, "Mechanical keyboard", 14_999));
            inventoryRepository.save(Inventory.create(productId, quantity));
        });
        return productId;
    }

    private int stockOf(ProductId productId) {
        return inventoryRepository.findByProductId(productId)
                .orElseThrow().availableQuantity();
    }
}
