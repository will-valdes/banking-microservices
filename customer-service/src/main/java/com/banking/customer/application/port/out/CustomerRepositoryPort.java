package com.banking.customer.application.port.out;

import com.banking.customer.domain.model.Customer;

import java.util.Optional;

public interface CustomerRepositoryPort {

    Customer save(Customer customer);

    Optional<Customer> findById(Long id);

    boolean existsByIdentification(String identification);

    PageResult<Customer> findAll(int page, int size);
}
