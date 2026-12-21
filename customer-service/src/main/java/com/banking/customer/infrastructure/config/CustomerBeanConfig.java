package com.banking.customer.infrastructure.config;

import com.banking.customer.application.port.out.CustomerEventPublisherPort;
import com.banking.customer.application.port.out.CustomerIdGeneratorPort;
import com.banking.customer.application.port.out.CustomerRepositoryPort;
import com.banking.customer.application.port.out.PasswordHasherPort;
import com.banking.customer.application.usecase.CreateCustomerUseCase;
import com.banking.customer.application.usecase.DeactivateCustomerUseCase;
import com.banking.customer.application.usecase.GetCustomerUseCase;
import com.banking.customer.application.usecase.UpdateCustomerUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.Clock;

@Configuration
public class CustomerBeanConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public BCryptPasswordEncoder bCryptPasswordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CreateCustomerUseCase createCustomerUseCase(
            CustomerRepositoryPort customerRepository,
            CustomerEventPublisherPort eventPublisher,
            PasswordHasherPort passwordHasher,
            CustomerIdGeneratorPort customerIdGenerator,
            Clock clock) {
        return new CreateCustomerUseCase(
                customerRepository, eventPublisher, passwordHasher, customerIdGenerator, clock);
    }

    @Bean
    public GetCustomerUseCase getCustomerUseCase(CustomerRepositoryPort customerRepository) {
        return new GetCustomerUseCase(customerRepository);
    }

    @Bean
    public UpdateCustomerUseCase updateCustomerUseCase(
            CustomerRepositoryPort customerRepository,
            CustomerEventPublisherPort eventPublisher,
            Clock clock) {
        return new UpdateCustomerUseCase(customerRepository, eventPublisher, clock);
    }

    @Bean
    public DeactivateCustomerUseCase deactivateCustomerUseCase(
            CustomerRepositoryPort customerRepository,
            CustomerEventPublisherPort eventPublisher,
            Clock clock) {
        return new DeactivateCustomerUseCase(customerRepository, eventPublisher, clock);
    }
}
