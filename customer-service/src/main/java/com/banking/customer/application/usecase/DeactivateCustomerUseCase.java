package com.banking.customer.application.usecase;

import com.banking.customer.application.exception.CustomerNotFoundException;
import com.banking.customer.application.port.out.CustomerEventPublisherPort;
import com.banking.customer.application.port.out.CustomerRepositoryPort;
import com.banking.customer.domain.event.DomainEvent;
import com.banking.customer.domain.model.Customer;

import java.time.Clock;
import java.util.List;

public final class DeactivateCustomerUseCase {

    private final CustomerRepositoryPort customerRepository;
    private final CustomerEventPublisherPort eventPublisher;
    private final Clock clock;

    public DeactivateCustomerUseCase(
            CustomerRepositoryPort customerRepository,
            CustomerEventPublisherPort eventPublisher,
            Clock clock) {
        this.customerRepository = customerRepository;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    public Customer deactivate(Long id) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new CustomerNotFoundException(id));
        customer.deactivate(clock.instant());
        List<DomainEvent> events = customer.pullDomainEvents();
        if (events.isEmpty()) {
            return customer;
        }

        Customer savedCustomer = customerRepository.save(customer);
        List<DomainEvent> savedEvents = savedCustomer.pullDomainEvents();
        eventPublisher.publishAll(savedEvents.isEmpty() ? events : savedEvents);
        return savedCustomer;
    }
}
