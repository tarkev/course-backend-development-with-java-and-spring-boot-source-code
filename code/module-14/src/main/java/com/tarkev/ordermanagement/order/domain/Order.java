package com.tarkev.ordermanagement.order.domain;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

public final class Order {

    private final OrderId id;
    private final CustomerId customerId;
    private final List<OrderItem> items;
    private final Instant createdAt;
    private OrderStatus status;

    private Order(OrderId id, CustomerId customerId, List<OrderItem> items,
            OrderStatus status, Instant createdAt) {
        this.id = Objects.requireNonNull(id, "Order ID is required.");
        this.customerId = Objects.requireNonNull(
                customerId, "Customer ID is required.");
        this.status = Objects.requireNonNull(
                status, "Order status is required.");
        this.createdAt = Objects.requireNonNull(
                createdAt, "Order creation time is required.");
        requireItems(items);
        requireUniqueProducts(items);
        this.items = List.copyOf(items);
    }

    public static Order create(OrderId id, CustomerId customerId,
            List<OrderItem> items, Instant createdAt) {
        return new Order(
                id, customerId, items, OrderStatus.UNPAID, createdAt);
    }

    public static Order reconstitute(OrderId id, CustomerId customerId,
            List<OrderItem> items, OrderStatus status, Instant createdAt) {
        return new Order(id, customerId, items, status, createdAt);
    }

    public void markPaid() {
        if (status != OrderStatus.UNPAID) {
            throw new OrderNotPayable();
        }
        status = OrderStatus.PAID;
    }

    public void markRefunded() {
        if (status != OrderStatus.PAID) {
            throw new OrderNotRefundable();
        }
        status = OrderStatus.REFUNDED;
    }

    public void cancel() {
        if (status != OrderStatus.UNPAID) {
            throw new OrderNotCancellable();
        }
        status = OrderStatus.CANCELLED;
    }

    public OrderId id() { return id; }

    public CustomerId customerId() { return customerId; }

    public List<OrderItem> items() { return items; }

    public OrderStatus status() { return status; }

    public Instant createdAt() { return createdAt; }

    public boolean belongsTo(CustomerId customerId) {
        return this.customerId.equals(customerId);
    }

    public long totalCents() {
        long total = 0;
        for (OrderItem item : items) {
            total = Math.addExact(total, item.totalCents());
        }
        return total;
    }

    private static void requireItems(List<OrderItem> items) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException(
                    "Order must contain at least one item.");
        }
        if (items.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException(
                    "Order items cannot contain null.");
        }
    }

    private static void requireUniqueProducts(List<OrderItem> items) {
        long uniqueProductCount =
                items.stream().map(OrderItem::productId).distinct().count();
        if (uniqueProductCount != items.size()) {
            throw new IllegalArgumentException(
                    "Order cannot contain duplicate Products.");
        }
    }
}
