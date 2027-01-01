package com.tarkev.ordermanagement.order.persistence;

import com.tarkev.ordermanagement.order.application.*;
import com.tarkev.ordermanagement.order.domain.CustomerId;
import com.tarkev.ordermanagement.order.domain.OrderId;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcIdempotencyRecordRepository
        implements IdempotencyRecordRepository {

    private final JdbcClient jdbc;

    public JdbcIdempotencyRecordRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean tryClaim(IdempotencyRecord record) {
        int inserted = jdbc.sql("""
                INSERT INTO idempotency_records (customer_id, idempotency_key,
                    request_fingerprint, order_id, created_at)
                VALUES (:customerId, :key, :fingerprint, :orderId, :createdAt)
                ON CONFLICT (customer_id, idempotency_key) DO NOTHING
                """)
                .param("customerId", record.customerId().value())
                .param("key", record.key().value())
                .param("fingerprint", record.fingerprint().value())
                .param("orderId", record.orderId().value())
                .param("createdAt", Timestamp.from(record.createdAt()))
                .update();
        return inserted == 1;
    }

    @Override
    public Optional<IdempotencyRecord> find(CustomerId customerId,
            IdempotencyKey key) {
        return jdbc.sql("""
                SELECT customer_id, idempotency_key, request_fingerprint,
                       order_id, created_at
                FROM idempotency_records
                WHERE customer_id = :customerId AND idempotency_key = :key
                """)
                .param("customerId", customerId.value())
                .param("key", key.value())
                .query(this::toRecord)
                .optional();
    }

    private IdempotencyRecord toRecord(ResultSet row, int rowNumber)
            throws SQLException {
        return new IdempotencyRecord(
                new CustomerId(row.getString("customer_id")),
                new IdempotencyKey(row.getObject("idempotency_key", UUID.class)),
                new RequestFingerprint(row.getString("request_fingerprint")),
                new OrderId(row.getObject("order_id", UUID.class)),
                row.getTimestamp("created_at").toInstant());
    }
}
