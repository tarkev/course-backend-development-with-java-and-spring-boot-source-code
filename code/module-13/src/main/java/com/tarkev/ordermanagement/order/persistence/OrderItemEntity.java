package com.tarkev.ordermanagement.order.persistence;

import jakarta.persistence.*;

import java.util.UUID;

@Entity
@Table(name = "order_items")
public class OrderItemEntity {

    @EmbeddedId
    private OrderItemEntityId id;

    @MapsId("orderId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id")
    private OrderEntity order;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Column(name = "unit_price_cents", nullable = false)
    private long unitPriceCents;

    protected OrderItemEntity() {
    }

    public OrderItemEntity(UUID productId, int quantity, long unitPriceCents) {
        this.id = new OrderItemEntityId(null, productId);
        this.quantity = quantity;
        this.unitPriceCents = unitPriceCents;
    }

    void attachTo(OrderEntity order) {
        this.order = order;
        this.id = new OrderItemEntityId(order.getId(), id.getProductId());
    }

    public UUID getProductId() {
        return id.getProductId();
    }

    public int getQuantity() {
        return quantity;
    }

    public long getUnitPriceCents() {
        return unitPriceCents;
    }
}
