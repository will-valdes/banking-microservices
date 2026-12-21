package com.banking.account.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "idempotency_key", schema = "account_schema")
public class IdempotencyKeyEntity {

    @Id
    @Column(name = "idempotency_key", length = 100)
    private String idempotencyKey;

    @Column(name = "movement_id")
    private Long movementId;

    @Column(name = "request_fingerprint", length = 128)
    private String requestFingerprint;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected IdempotencyKeyEntity() {
    }

    public IdempotencyKeyEntity(
            String idempotencyKey, Long movementId, String requestFingerprint, Instant createdAt) {
        this.idempotencyKey = idempotencyKey;
        this.movementId = movementId;
        this.requestFingerprint = requestFingerprint;
        this.createdAt = createdAt;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public Long getMovementId() {
        return movementId;
    }

    public String getRequestFingerprint() {
        return requestFingerprint;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
