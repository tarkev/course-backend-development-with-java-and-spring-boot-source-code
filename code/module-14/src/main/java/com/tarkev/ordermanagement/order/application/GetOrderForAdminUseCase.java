package com.tarkev.ordermanagement.order.application;

import com.tarkev.ordermanagement.order.domain.Order;
import com.tarkev.ordermanagement.order.domain.OrderId;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class GetOrderForAdminUseCase {

    private final OrderRepository orderRepository;

    public GetOrderForAdminUseCase(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Transactional(readOnly = true)
    public Order execute(OrderId orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(OrderNotFound::new);
    }
}
