package com.banking.customer.application.usecase;

import com.banking.customer.application.command.CreateCustomerCommand;
import com.banking.customer.application.exception.DuplicateIdentificationException;
import com.banking.customer.application.port.out.CustomerEventPublisherPort;
import com.banking.customer.application.port.out.CustomerIdGeneratorPort;
import com.banking.customer.application.port.out.CustomerRepositoryPort;
import com.banking.customer.application.port.out.PasswordHasherPort;
import com.banking.customer.domain.model.Customer;

import java.time.Clock;

public final class CreateCustomerUseCase {

    private final CustomerRepositoryPort customerRepository;
    private final CustomerEventPublisherPort eventPublisher;
    private final PasswordHasherPort passwordHasher;
    private final CustomerIdGeneratorPort customerIdGenerator;
    private final Clock clock;

    public CreateCustomerUseCase(
            CustomerRepositoryPort customerRepository,
            CustomerEventPublisherPort eventPublisher,
            PasswordHasherPort passwordHasher,
            CustomerIdGeneratorPort customerIdGenerator,
            Clock clock) {
        this.customerRepository = customerRepository;
        this.eventPublisher = eventPublisher;
        this.passwordHasher = passwordHasher;
        this.customerIdGenerator = customerIdGenerator;
        this.clock = clock;
    }

    public Customer create(CreateCustomerCommand command) {
        if (customerRepository.existsByIdentification(command.identification())) {
            throw new DuplicateIdentificationException(command.identification());
        }

        Customer customer = Customer.create(
                customerIdGenerator.nextId(),
                command.name(),
                command.gender(),
                command.age(),
                command.identification(),
                command.address(),
                command.phone(),
                passwordHasher.hash(command.rawPassword()),
                clock.instant());

        Customer savedCustomer = customerRepository.save(customer);
        eventPublisher.publishAll(savedCustomer.pullDomainEvents());
        return savedCustomer;
    }
}
