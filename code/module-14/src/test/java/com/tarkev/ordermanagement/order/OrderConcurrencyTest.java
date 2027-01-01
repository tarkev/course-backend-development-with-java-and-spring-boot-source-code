package com.tarkev.ordermanagement.order;

import com.tarkev.ordermanagement.Race;
import com.tarkev.ordermanagement.TestcontainersConfiguration;
import com.tarkev.ordermanagement.inventory.application.InventoryRepository;
import com.tarkev.ordermanagement.inventory.domain.Inventory;
import com.tarkev.ordermanagement.order.application.*;
import com.tarkev.ordermanagement.order.domain.*;
import com.tarkev.ordermanagement.payment.application.*;
import com.tarkev.ordermanagement.payment.domain.PaymentAttemptStatus;
import com.tarkev.ordermanagement.product.application.ProductRepository;
import com.tarkev.ordermanagement.product.domain.Product;
import com.tarkev.ordermanagement.product.domain.ProductId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class OrderConcurrencyTest {

    private final CustomerId customer = new CustomerId("customer-42");
    private final CountDownLatch providerCalled = new CountDownLatch(1);
    private final CountDownLatch providerMayAnswer = new CountDownLatch(1);

    @Autowired CreateOrderUseCase createOrder;
    @Autowired CancelOrderUseCase cancelOrder;
    @Autowired PayOrderUseCase payOrder;
    @Autowired ProductRepository productRepository;
    @Autowired InventoryRepository inventoryRepository;
    @Autowired OrderRepository orderRepository;
    @Autowired PaymentAttemptRepository attemptRepository;
    @Autowired TransactionTemplate transaction;

    @MockitoBean PaymentService paymentService;

    private ProductId productId;
    private OrderId orderId;

    @BeforeEach
    void unpaidOrderOfTwoUnitsFromStockOfTen() {
        productId = ProductId.newId();
        transaction.executeWithoutResult(tx -> {
            productRepository.save(
                    Product.create(productId, "Mechanical keyboard", 14_999));
            inventoryRepository.save(Inventory.create(productId, 10));
        });
        orderId = createOrder.execute(new CreateOrderCommand(customer,
                new IdempotencyKey(UUID.randomUUID()),
                List.of(new CreateOrderCommand.Item(productId, 2)))).order().id();
    }

    @Test
    void concurrentCancellationsRestoreInventoryOnce() throws Exception {
        List<Object> outcomes = Race.run(this::cancel, this::cancel);

        assertThat(outcomes).containsExactlyInAnyOrder(
                "CANCELLED", "OrderNotCancellable");
        assertThat(statusOfOrder()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(stock()).isEqualTo(10);
    }

    @Test
    void concurrentPaymentsCallTheProviderOnce() throws Exception {
        when(paymentService.pay(any()))
                .thenReturn(PaymentResult.succeeded("pay-" + orderId.value()));

        List<Object> outcomes = Race.run(this::pay, this::pay);

        assertThat(outcomes).contains("PAID")
                .containsAnyOf("PaymentInProgress", "OrderNotPayable");
        verify(paymentService, times(1)).pay(any());
    }

    @Test
    void cancellationIsRefusedWhilePaymentIsInFlight() throws Exception {
        when(paymentService.pay(any())).thenAnswer(invocation -> {
            providerCalled.countDown();
            providerMayAnswer.await(5, TimeUnit.SECONDS);
            return PaymentResult.succeeded("pay-" + orderId.value());
        });
        CompletableFuture<String> payment = CompletableFuture.supplyAsync(this::pay);
        assertThat(providerCalled.await(5, TimeUnit.SECONDS)).isTrue();

        assertThatThrownBy(this::cancel).isInstanceOf(PaymentInProgress.class);
        assertThat(stock()).isEqualTo(8);

        providerMayAnswer.countDown();
        assertThat(payment).succeedsWithin(Duration.ofSeconds(5)).isEqualTo("PAID");
        assertThatThrownBy(this::cancel).isInstanceOf(OrderNotCancellable.class);
        assertThat(stock()).isEqualTo(8);
    }

    @Test
    void unknownOutcomeKeepsCancellationBlocked() {
        when(paymentService.pay(any()))
                .thenThrow(new PaymentOutcomeUnknown("Request cancelled", null));

        assertThatThrownBy(this::pay).isInstanceOf(PaymentOutcomeUnknown.class);
        assertThat(attemptStatus()).isEqualTo(PaymentAttemptStatus.UNKNOWN);
        assertThatThrownBy(this::cancel).isInstanceOf(PaymentInProgress.class);
        assertThat(stock()).isEqualTo(8);
    }

    @Test
    void declinedPaymentReleasesCancellation() {
        when(paymentService.pay(any()))
                .thenReturn(PaymentResult.declined("Card declined"));

        assertThatThrownBy(this::pay).isInstanceOf(PaymentDeclined.class);
        assertThat(cancel()).isEqualTo("CANCELLED");
        assertThat(stock()).isEqualTo(10);
    }

    @Test
    void cancelledOrderNeverReachesTheProvider() {
        cancel();

        assertThatThrownBy(this::pay).isInstanceOf(OrderNotPayable.class);
        verify(paymentService, never()).pay(any());
        assertThat(stock()).isEqualTo(10);
    }

    private String cancel() {
        return cancelOrder.execute(new CancelOrderCommand(customer, orderId))
                .status().name();
    }

    private String pay() {
        return payOrder.execute(new PayOrderCommand(customer, orderId))
                .status().name();
    }

    private OrderStatus statusOfOrder() {
        return orderRepository.findOwnedById(orderId, customer)
                .orElseThrow().status();
    }

    private int stock() {
        return inventoryRepository.findByProductId(productId)
                .orElseThrow().availableQuantity();
    }

    private PaymentAttemptStatus attemptStatus() {
        return attemptRepository.findUnresolvedByOrderId(orderId)
                .orElseThrow().status();
    }
}
