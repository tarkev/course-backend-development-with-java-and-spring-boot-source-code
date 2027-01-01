package com.tarkev.ordermanagement.order.persistence;

import static org.assertj.core.api.Assertions.*;

import com.tarkev.ordermanagement.TestcontainersConfiguration;
import com.tarkev.ordermanagement.order.application.OrderRepository;
import com.tarkev.ordermanagement.order.application.OrderSummary;
import com.tarkev.ordermanagement.order.domain.*;
import com.tarkev.ordermanagement.product.application.ProductRepository;
import com.tarkev.ordermanagement.product.domain.Product;
import com.tarkev.ordermanagement.product.domain.ProductId;
import com.tarkev.ordermanagement.product.persistence.JpaProductRepository;
import com.tarkev.ordermanagement.shared.application.PageQuery;
import com.tarkev.ordermanagement.shared.application.PageResult;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import({TestcontainersConfiguration.class,
        JpaOrderRepository.class, JpaProductRepository.class})
class JpaOrderRepositoryTest {

    private static final CustomerId CUSTOMER =
            new CustomerId("auth0|customer-123");
    private static final Instant TEN = Instant.parse("2026-10-04T10:00:00Z");

    @Autowired
    OrderRepository orders;

    @Autowired
    ProductRepository products;

    @Autowired
    TestEntityManager entityManager;

    private final Product keyboard =
            Product.create(ProductId.newId(), "Mechanical Keyboard", 8990);
    private final Product mouse =
            Product.create(ProductId.newId(), "Wireless Mouse", 6950);

    @BeforeEach
    void productsExist() {
        products.save(keyboard);
        products.save(mouse);
    }

    @Test
    void savesAndReloadsOrderWithHistoricalPrices() {
        Order order = Order.create(OrderId.newId(), CUSTOMER,
                List.of(new OrderItem(keyboard.id(), 2, 8990),
                        new OrderItem(mouse.id(), 1, 6950)), TEN);
        orders.save(order);
        keyboard.changePrice(9990);
        products.save(keyboard);
        flushAndClear();

        Order reloaded =
                orders.findOwnedById(order.id(), CUSTOMER).orElseThrow();

        assertThat(reloaded.customerId()).isEqualTo(CUSTOMER);
        assertThat(reloaded.status()).isEqualTo(OrderStatus.UNPAID);
        assertThat(reloaded.createdAt()).isEqualTo(TEN);
        assertThat(reloaded.items()).containsExactlyInAnyOrder(
                new OrderItem(keyboard.id(), 2, 8990),
                new OrderItem(mouse.id(), 1, 6950));
        assertThat(reloaded.totalCents()).isEqualTo(24930);
    }

    @Test
    void persistsStatusChange() {
        OrderId orderId = save(id(1), CUSTOMER, TEN);
        flushAndClear();

        Order loaded = orders.findOwnedForUpdate(orderId, CUSTOMER).orElseThrow();
        loaded.markPaid();
        orders.save(loaded);
        flushAndClear();

        assertThat(orders.findOwnedById(orderId, CUSTOMER).orElseThrow()
                .status()).isEqualTo(OrderStatus.PAID);
    }

    @Test
    void pagesHistoryNewestFirstWithIdAsTieBreaker() {
        OrderId first = save(id(1), CUSTOMER, TEN);
        OrderId second = save(id(2), CUSTOMER, TEN);
        OrderId newest = save(id(3), CUSTOMER, TEN.plusSeconds(3600));
        OrderId oldest = save(id(4), CUSTOMER, TEN.minusSeconds(3600));
        OrderId older = save(id(5), CUSTOMER, TEN.minusSeconds(1800));
        save(id(6), new CustomerId("customer-999"), TEN);
        flushAndClear();

        assertThat(page(0)).containsExactly(newest, second);
        assertThat(page(1)).containsExactly(first, older);
        assertThat(page(2)).containsExactly(oldest);
        assertThat(page(100)).isEmpty();
        PageResult<OrderSummary> page =
                orders.findByCustomer(CUSTOMER, new PageQuery(0, 2));
        assertThat(page.totalItems()).isEqualTo(5);
        assertThat(page.totalPages()).isEqualTo(3);
    }

    private List<OrderId> page(int number) {
        return orders.findByCustomer(CUSTOMER, new PageQuery(number, 2))
                .items().stream().map(OrderSummary::id).toList();
    }

    private OrderId save(UUID id, CustomerId customer, Instant createdAt) {
        Order order = Order.create(new OrderId(id), customer,
                List.of(new OrderItem(keyboard.id(), 1, 8990)), createdAt);
        orders.save(order);
        return order.id();
    }

    private static UUID id(int n) {
        return UUID.fromString("00000000-0000-0000-0000-00000000000" + n);
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
