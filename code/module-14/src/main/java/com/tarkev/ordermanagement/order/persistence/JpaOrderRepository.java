package com.tarkev.ordermanagement.order.persistence;

import com.tarkev.ordermanagement.order.application.OrderRepository;
import com.tarkev.ordermanagement.order.application.OrderSummary;
import com.tarkev.ordermanagement.order.domain.*;
import com.tarkev.ordermanagement.product.domain.ProductId;
import com.tarkev.ordermanagement.shared.application.PageQuery;
import com.tarkev.ordermanagement.shared.application.PageResult;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class JpaOrderRepository implements OrderRepository {

    private final OrderJpaRepository repository;
    private final EntityManager entityManager;

    public JpaOrderRepository(
            OrderJpaRepository repository, EntityManager entityManager) {
        this.repository = repository;
        this.entityManager = entityManager;
    }

    @Override
    public void save(Order order) {
        OrderEntity existing =
                entityManager.find(OrderEntity.class, order.id().value());
        if (existing == null) {
            entityManager.persist(toEntity(order));
        } else {
            existing.setStatus(order.status());
        }
    }

    @Override
    public Optional<Order> findOwnedById(OrderId orderId, CustomerId customerId) {
        return repository.findOwnedWithItems(orderId.value(), customerId.value())
                .map(this::toDomain);
    }

    @Override
    public Optional<Order> findOwnedForUpdate(
            OrderId orderId, CustomerId customerId) {
        return repository.findOwnedForUpdate(orderId.value(), customerId.value())
                .map(this::toDomain);
    }

    @Override
    public PageResult<OrderSummary> findByCustomer(
            CustomerId customerId, PageQuery page) {
        Pageable pageable = PageRequest.of(page.page(), page.size(),
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        Page<OrderSummaryRow> rows = repository.findSummariesByCustomerId(
                customerId.value(), pageable);
        return new PageResult<>(
                rows.getContent().stream().map(this::toSummary).toList(),
                rows.getNumber(), rows.getSize(),
                rows.getTotalElements(), rows.getTotalPages());
    }

    private OrderEntity toEntity(Order order) {
        OrderEntity entity = new OrderEntity(order.id().value(),
                order.customerId().value(), order.status(), order.createdAt());
        for (OrderItem item : order.items()) {
            entity.addItem(new OrderItemEntity(item.productId().value(),
                    item.quantity(), item.unitPriceCents()));
        }
        return entity;
    }

    private Order toDomain(OrderEntity entity) {
        return Order.reconstitute(
                new OrderId(entity.getId()),
                new CustomerId(entity.getCustomerId()),
                entity.getItems().stream()
                        .map(item -> new OrderItem(
                                new ProductId(item.getProductId()),
                                item.getQuantity(), item.getUnitPriceCents()))
                        .toList(),
                entity.getStatus(), entity.getCreatedAt());
    }

    private OrderSummary toSummary(OrderSummaryRow row) {
        return new OrderSummary(new OrderId(row.getId()), row.getStatus(),
                row.getCreatedAt(), row.getTotalCents());
    }

    @Override
    public Optional<Order> findById(OrderId orderId) {
        return repository.findWithItems(orderId.value()).map(this::toDomain);
    }

    @Override
    public Optional<Order> findByIdForUpdate(OrderId orderId) {
        return repository.findByIdForUpdate(orderId.value()).map(this::toDomain);
    }
}
