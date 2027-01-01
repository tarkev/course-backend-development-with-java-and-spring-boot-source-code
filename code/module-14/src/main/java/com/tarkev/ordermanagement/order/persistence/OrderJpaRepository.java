package com.tarkev.ordermanagement.order.persistence;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

interface OrderJpaRepository extends JpaRepository<OrderEntity, UUID> {

    @Query("""
            select o from OrderEntity o join fetch o.items
            where o.id = :orderId and o.customerId = :customerId
            """)
    Optional<OrderEntity> findOwnedWithItems(UUID orderId, String customerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select o from OrderEntity o join fetch o.items
            where o.id = :orderId and o.customerId = :customerId
            """)
    Optional<OrderEntity> findOwnedForUpdate(UUID orderId, String customerId);

    @Query(value = """
            select o.id as id, o.status as status, o.createdAt as createdAt,
                   sum(i.quantity * i.unitPriceCents) as totalCents
            from OrderEntity o join o.items i
            where o.customerId = :customerId
            group by o.id, o.status, o.createdAt
            """,
            countQuery = """
            select count(o) from OrderEntity o
            where o.customerId = :customerId
            """)
    Page<OrderSummaryRow> findSummariesByCustomerId(
            String customerId, Pageable pageable);

    @Query("""
            select o from OrderEntity o join fetch o.items
            where o.id = :orderId
            """)
    Optional<OrderEntity> findWithItems(UUID orderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select o from OrderEntity o join fetch o.items
            where o.id = :orderId
            """)
    Optional<OrderEntity> findByIdForUpdate(UUID orderId);
}
