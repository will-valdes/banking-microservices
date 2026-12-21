package com.banking.customer.domain.event;

import java.time.Instant;

public record CustomerUpdatedEvent(
        String eventId,
        Long customerId,
        String name,
        boolean status,
        long version,
        Instant occurredAt) implements DomainEvent {
}
