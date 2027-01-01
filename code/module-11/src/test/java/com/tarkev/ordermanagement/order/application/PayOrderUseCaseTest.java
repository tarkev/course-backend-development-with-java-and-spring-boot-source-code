package com.tarkev.ordermanagement.order.application;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.tarkev.ordermanagement.order.domain.*;
import com.tarkev.ordermanagement.payment.application.*;
import com.tarkev.ordermanagement.payment.domain.PaymentAttemptStatus;
import com.tarkev.ordermanagement.product.domain.ProductId;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.*;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class PayOrderUseCaseTest {

    private static final Instant NOW = Instant.parse("2026-10-04T12:00:00Z");
    private static final CustomerId CUSTOMER = new CustomerId("customer-123");

    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private final InMemoryPaymentAttemptRepository attempts =
            new InMemoryPaymentAttemptRepository();
    private final PaymentService paymentService = mock(PaymentService.class);
    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final PayOrderUseCase useCase = new PayOrderUseCase(
            orderRepository, attempts, paymentService,
            new TransactionTemplate(mock(PlatformTransactionManager.class)),
            Clock.fixed(NOW, ZoneOffset.UTC), new PaymentMetrics(registry));

    private final Order order = Order.create(OrderId.newId(), CUSTOMER,
            List.of(new OrderItem(ProductId.newId(), 2, 8990),
                    new OrderItem(ProductId.newId(), 1, 6950)),
            NOW);

    @Test
    void chargesTheOrderTotalAndMarksTheOrderPaid() {
        ownedOrderIs(order);
        when(paymentService.pay(any()))
                .thenReturn(PaymentResult.succeeded("pay_123"));

        Order paid = useCase.execute(payCommand());

        verify(paymentService).pay(new PaymentRequest(order.id(), 24930));
        assertThat(paid.status()).isEqualTo(OrderStatus.PAID);
        assertThat(attempts.all()).singleElement().satisfies(attempt -> {
            assertThat(attempt.status()).isEqualTo(PaymentAttemptStatus.SUCCEEDED);
            assertThat(attempt.providerReference()).isEqualTo("pay_123");
        });
    }

    @Test
    void unknownOutcomeIsNotADeclineAndBlocksASecondCharge() {
        ownedOrderIs(order);
        when(paymentService.pay(any())).thenThrow(
                new PaymentOutcomeUnknown("read timeout", null));

        assertThatThrownBy(() -> useCase.execute(payCommand()))
                .isInstanceOf(PaymentOutcomeUnknown.class);
        assertThat(order.status()).isEqualTo(OrderStatus.UNPAID);
        assertThat(attempts.all()).singleElement().extracting("status")
                .isEqualTo(PaymentAttemptStatus.UNKNOWN);

        assertThatThrownBy(() -> useCase.execute(payCommand()))
                .isInstanceOf(PaymentInProgress.class);
        verify(paymentService).pay(any());
    }

    @Test
    void successIsCountedOnce() {
        ownedOrderIs(order);
        when(paymentService.pay(any()))
                .thenReturn(PaymentResult.succeeded("pay_123"));

        useCase.execute(payCommand());

        assertThat(attemptCount("succeeded")).isEqualTo(1.0);
    }

    @Test
    void declineIsCountedAsDeclined() {
        ownedOrderIs(order);
        when(paymentService.pay(any()))
                .thenReturn(PaymentResult.declined("insufficient funds"));

        assertThatThrownBy(() -> useCase.execute(payCommand()))
                .isInstanceOf(PaymentDeclined.class);

        assertThat(attemptCount("declined")).isEqualTo(1.0);
        assertThat(attemptCount("succeeded")).isZero();
    }

    @Test
    void timeoutIsCountedAsUnknownNotAsDecline() {
        ownedOrderIs(order);
        when(paymentService.pay(any())).thenThrow(
                new PaymentOutcomeUnknown("read timeout", null));

        assertThatThrownBy(() -> useCase.execute(payCommand()))
                .isInstanceOf(PaymentOutcomeUnknown.class);

        assertThat(attemptCount("unknown")).isEqualTo(1.0);
        assertThat(attemptCount("declined")).isZero();
        assertThat(registry.get("payment.attempts").counters())
                .allSatisfy(counter -> assertThat(counter.getId().getTags())
                        .extracting(Tag::getKey).containsExactly("outcome"));
    }

    @Test
    void refusedConnectionIsCountedAsUnavailable() {
        ownedOrderIs(order);
        when(paymentService.pay(any())).thenThrow(
                new PaymentProviderUnavailable("connection refused", null));

        assertThatThrownBy(() -> useCase.execute(payCommand()))
                .isInstanceOf(PaymentProviderUnavailable.class);

        assertThat(attemptCount("unavailable")).isEqualTo(1.0);
    }

    @Test
    void ineligibleOrderIsNotAPaymentAttempt() {
        order.cancel();
        ownedOrderIs(order);

        assertThatThrownBy(() -> useCase.execute(payCommand()))
                .isInstanceOf(OrderNotPayable.class);

        assertThat(registry.get("payment.attempts").counters())
                .allSatisfy(counter -> assertThat(counter.count()).isZero());
    }

    private double attemptCount(String outcome) {
        return registry.get("payment.attempts").tag("outcome", outcome)
                .counter().count();
    }

    private void ownedOrderIs(Order owned) {
        when(orderRepository.findOwnedForUpdate(owned.id(), CUSTOMER))
                .thenReturn(Optional.of(owned));
    }

    private PayOrderCommand payCommand() {
        return new PayOrderCommand(CUSTOMER, order.id());
    }
}
