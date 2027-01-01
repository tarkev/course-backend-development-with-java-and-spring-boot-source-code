package com.tarkev.ordermanagement.order.application;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.tarkev.ordermanagement.order.domain.*;
import com.tarkev.ordermanagement.payment.application.*;
import com.tarkev.ordermanagement.payment.domain.PaymentAttemptStatus;
import com.tarkev.ordermanagement.product.domain.ProductId;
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
    private final PayOrderUseCase useCase = new PayOrderUseCase(
            orderRepository, attempts, paymentService,
            new TransactionTemplate(mock(PlatformTransactionManager.class)),
            Clock.fixed(NOW, ZoneOffset.UTC));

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

    private void ownedOrderIs(Order owned) {
        when(orderRepository.findOwnedForUpdate(owned.id(), CUSTOMER))
                .thenReturn(Optional.of(owned));
    }

    private PayOrderCommand payCommand() {
        return new PayOrderCommand(CUSTOMER, order.id());
    }
}
