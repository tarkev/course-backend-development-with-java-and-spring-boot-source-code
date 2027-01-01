package com.tarkev.ordermanagement.order.application;

import com.tarkev.ordermanagement.order.domain.CustomerId;
import com.tarkev.ordermanagement.shared.application.PageQuery;
import com.tarkev.ordermanagement.shared.application.PageResult;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class GetOrderHistoryUseCase {

    private final OrderRepository orderRepository;

    public GetOrderHistoryUseCase(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Transactional(readOnly = true)
    public PageResult<OrderSummary> execute(
            CustomerId customerId, PageQuery pageQuery) {
        return orderRepository.findByCustomer(customerId, pageQuery);
    }
}
