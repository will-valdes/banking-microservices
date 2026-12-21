package com.banking.customer.application.usecase;

import com.banking.customer.application.command.PatchCustomerCommand;
import com.banking.customer.application.command.UpdateCustomerCommand;
import com.banking.customer.application.exception.CustomerNotFoundException;
import com.banking.customer.application.port.out.CustomerEventPublisherPort;
import com.banking.customer.application.port.out.CustomerRepositoryPort;
import com.banking.customer.domain.model.Customer;

import java.time.Clock;

public final class UpdateCustomerUseCase {

    private final CustomerRepositoryPort customerRepository;
    private final CustomerEventPublisherPort eventPublisher;
    private final Clock clock;

    public UpdateCustomerUseCase(
            CustomerRepositoryPort customerRepository,
            CustomerEventPublisherPort eventPublisher,
            Clock clock) {
        this.customerRepository = customerRepository;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    public Customer update(UpdateCustomerCommand command) {
        Customer customer = findCustomer(command.id());
        customer.updateProfile(
                command.name(),
                command.gender(),
                command.age(),
                command.address(),
                command.phone(),
                clock.instant());
        return saveAndPublish(customer);
    }

    public Customer patch(PatchCustomerCommand command) {
        Customer customer = findCustomer(command.id());
        if (command.address() == null && command.phone() == null) {
            throw new IllegalArgumentException("At least one contact field must be provided");
        }
        String address = command.address() == null ? customer.address() : command.address();
        String phone = command.phone() == null ? customer.phone() : command.phone();
        customer.updateContactInfo(address, phone, clock.instant());
        return saveAndPublish(customer);
    }

    private Customer findCustomer(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new CustomerNotFoundException(id));
    }

    private Customer saveAndPublish(Customer customer) {
        Customer savedCustomer = customerRepository.save(customer);
        eventPublisher.publishAll(savedCustomer.pullDomainEvents());
        return savedCustomer;
    }
}
