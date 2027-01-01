package com.tarkev.ordermanagement.order.application;

import com.tarkev.ordermanagement.order.domain.CustomerId;
import com.tarkev.ordermanagement.order.domain.Order;
import com.tarkev.ordermanagement.order.domain.OrderId;
import java.util.Optional;

public interface OrderRepository {

    void save(Order order);

    Optional<Order> findOwnedById(OrderId orderId, CustomerId customerId);

    Optional<Order> findOwnedForUpdate(OrderId orderId, CustomerId customerId);
}
