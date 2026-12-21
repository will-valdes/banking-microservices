package com.banking.customer.infrastructure.persistence.adapter;

import com.banking.customer.application.port.out.CustomerIdGeneratorPort;
import com.banking.customer.infrastructure.persistence.repository.CustomerJpaRepository;
import org.springframework.stereotype.Component;

@Component
public class PostgresCustomerIdGeneratorAdapter implements CustomerIdGeneratorPort {

    private final CustomerJpaRepository customerJpaRepository;

    public PostgresCustomerIdGeneratorAdapter(CustomerJpaRepository customerJpaRepository) {
        this.customerJpaRepository = customerJpaRepository;
    }

    @Override
    public Long nextId() {
        return customerJpaRepository.nextPersonId();
    }
}
