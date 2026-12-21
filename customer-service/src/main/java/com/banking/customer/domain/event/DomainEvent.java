package com.banking.customer.domain.event;

import java.time.Instant;

public interface DomainEvent {

    String eventId();

    Instant occurredAt();

    long version();
}
