package com.banking.account.infrastructure.messaging;

import java.time.Instant;

public record CustomerIntegrationEvent(
        String eventId,
        String eventType,
        Long customerId,
        String name,
        boolean status,
        long version,
        Instant occurredAt) {
}
