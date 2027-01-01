package com.tarkev.ordermanagement.order.application;

import com.tarkev.ordermanagement.order.domain.CustomerId;
import com.tarkev.ordermanagement.product.domain.ProductId;
import java.util.List;

public record CreateOrderCommand(CustomerId customerId, List<Item> items) {

    public record Item(ProductId productId, int quantity) {
    }
}
