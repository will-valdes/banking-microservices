package com.banking.customer.application.port.out;

import com.banking.customer.domain.event.DomainEvent;

import java.util.List;

public interface CustomerEventPublisherPort {

    void publishAll(List<DomainEvent> events);
}
