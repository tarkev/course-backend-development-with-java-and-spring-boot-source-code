package com.tarkev.ordermanagement.order.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

import com.tarkev.ordermanagement.TestcontainersConfiguration;
import com.tarkev.ordermanagement.inventory.application.InventoryRepository;
import com.tarkev.ordermanagement.inventory.domain.InsufficientInventory;
import com.tarkev.ordermanagement.inventory.domain.Inventory;
import com.tarkev.ordermanagement.order.domain.CustomerId;
import com.tarkev.ordermanagement.order.domain.Order;
import com.tarkev.ordermanagement.product.application.ProductRepository;
import com.tarkev.ordermanagement.product.domain.Product;
import com.tarkev.ordermanagement.product.domain.ProductId;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class CreateOrderTransactionIntegrationTest {

    private static final ProductId PRODUCT_A = productId(1);
    private static final ProductId PRODUCT_B = productId(2);
    private static final CustomerId CUSTOMER = new CustomerId("customer-123");

    @Autowired private CreateOrderUseCase createOrderUseCase;
    @Autowired private ProductRepository productRepository;
    @Autowired private InventoryRepository inventoryRepository;
    @Autowired private TransactionTemplate transactionTemplate;
    @Autowired private JdbcTemplate jdbcTemplate;
    @MockitoSpyBean private OrderRepository orderRepository;

    @BeforeEach
    void cleanDatabase() {
        jdbcTemplate.execute(
                "TRUNCATE idempotency_records, payment_attempts, order_items, "
                        + "orders, inventory, products");
    }

    @Test
    void commitsInventoryAndOrderTogether() {
        givenProduct(PRODUCT_A, 8990, 10);
        givenProduct(PRODUCT_B, 2490, 10);

        Order order = createOrderUseCase.execute(
                command(item(PRODUCT_A, 2), item(PRODUCT_B, 3))).order();

        assertThat(availableQuantity(PRODUCT_A)).isEqualTo(8);
        assertThat(availableQuantity(PRODUCT_B)).isEqualTo(7);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT status FROM orders WHERE id = ? AND customer_id = ?",
                String.class, order.id().value(), CUSTOMER.value()))
                .isEqualTo("UNPAID");
        assertThat(jdbcTemplate.queryForList(
                "SELECT unit_price_cents FROM order_items"
                        + " WHERE order_id = ? ORDER BY product_id",
                Long.class, order.id().value()))
                .containsExactly(8990L, 2490L);
    }

    @Test
    void rollsBackEarlierInventoryConsumptionWhenLaterItemFails() {
        givenProduct(PRODUCT_A, 8990, 10);
        givenProduct(PRODUCT_B, 2490, 1);
        CreateOrderCommand command =
                command(item(PRODUCT_A, 2), item(PRODUCT_B, 5));

        assertThatThrownBy(() -> createOrderUseCase.execute(command))
                .isInstanceOf(InsufficientInventory.class);

        assertThat(availableQuantity(PRODUCT_A)).isEqualTo(10);
        assertThat(availableQuantity(PRODUCT_B)).isEqualTo(1);
        assertThat(rowCount("orders")).isZero();
        assertThat(rowCount("order_items")).isZero();
    }

    @Test
    void rollsBackInventoryWhenOrderPersistenceFails() {
        givenProduct(PRODUCT_A, 8990, 10);
        givenProduct(PRODUCT_B, 2490, 10);
        doThrow(new RuntimeException("Simulated persistence failure"))
                .when(orderRepository).save(any());
        CreateOrderCommand command =
                command(item(PRODUCT_A, 2), item(PRODUCT_B, 3));

        assertThatThrownBy(() -> createOrderUseCase.execute(command))
                .hasMessage("Simulated persistence failure");

        assertThat(availableQuantity(PRODUCT_A)).isEqualTo(10);
        assertThat(availableQuantity(PRODUCT_B)).isEqualTo(10);
        assertThat(rowCount("orders")).isZero();
    }

    private void givenProduct(ProductId id, long priceCents, int quantity) {
        transactionTemplate.executeWithoutResult(status -> {
            productRepository.save(
                    Product.create(id, "Product " + id.value(), priceCents));
            inventoryRepository.save(Inventory.create(id, quantity));
        });
    }

    private int availableQuantity(ProductId id) {
        return jdbcTemplate.queryForObject(
                "SELECT available_quantity FROM inventory WHERE product_id = ?",
                Integer.class, id.value());
    }

    private int rowCount(String table) {
        return jdbcTemplate.queryForObject(
                "SELECT count(*) FROM " + table, Integer.class);
    }

    private static CreateOrderCommand command(CreateOrderCommand.Item... items) {
        return new CreateOrderCommand(CUSTOMER,
                new IdempotencyKey(UUID.randomUUID()), List.of(items));
    }

    private static CreateOrderCommand.Item item(ProductId id, int quantity) {
        return new CreateOrderCommand.Item(id, quantity);
    }

    private static ProductId productId(int n) {
        return new ProductId(UUID.fromString(
                "00000000-0000-0000-0000-00000000000" + n));
    }
}
