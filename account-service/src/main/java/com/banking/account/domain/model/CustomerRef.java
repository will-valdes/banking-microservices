package com.banking.account.domain.model;

import com.banking.account.domain.exception.DomainException;

import java.time.Instant;
import java.util.Objects;

public record CustomerRef(
        Long customerId,
        String name,
        boolean status,
        long version,
        String lastEventId,
        Instant updatedAt) {

    public CustomerRef {
        if (customerId == null || customerId <= 0) {
            throw new DomainException("customer ID must be positive");
        }
        if (name == null || name.isBlank()) {
            throw new DomainException("customer name must not be blank");
        }
        if (version < 1) {
            throw new DomainException("customer version must be positive");
        }
        if (updatedAt == null) {
            throw new DomainException("customer updated time must not be null");
        }
    }

    public boolean isActive() {
        return status;
    }

    public boolean shouldApplyUpdate(long incomingVersion, String incomingEventId) {
        return incomingVersion > version && !Objects.equals(lastEventId, incomingEventId);
    }
}
