package com.tarkev.ordermanagement.product.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "products")
public class ProductEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "price_cents", nullable = false)
    private long priceCents;

    @Column(name = "active", nullable = false)
    private boolean active;

    protected ProductEntity() {
    }

    public ProductEntity(
            UUID id, String name, long priceCents, boolean active) {
        this.id = id;
        this.name = name;
        this.priceCents = priceCents;
        this.active = active;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public long getPriceCents() {
        return priceCents;
    }

    public boolean isActive() {
        return active;
    }

    void setName(String name) {
        this.name = name;
    }

    void setPriceCents(long priceCents) {
        this.priceCents = priceCents;
    }

    void setActive(boolean active) {
        this.active = active;
    }
}
