package com.banking.account.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "customer_ref", schema = "account_schema")
public class CustomerRefEntity {

    @Id
    @Column(name = "customer_id")
    private Long customerId;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "status", nullable = false)
    private boolean status;

    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "last_event_id", length = 100)
    private String lastEventId;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CustomerRefEntity() {
    }

    public CustomerRefEntity(
            Long customerId, String name, boolean status, long version, String lastEventId, Instant updatedAt) {
        this.customerId = customerId;
        this.name = name;
        this.status = status;
        this.version = version;
        this.lastEventId = lastEventId;
        this.updatedAt = updatedAt;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public String getName() {
        return name;
    }

    public boolean isStatus() {
        return status;
    }

    public long getVersion() {
        return version;
    }

    public String getLastEventId() {
        return lastEventId;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
