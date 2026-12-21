package com.banking.customer.application.usecase;

import com.banking.customer.application.exception.CustomerNotFoundException;
import com.banking.customer.application.port.out.CustomerRepositoryPort;
import com.banking.customer.application.port.out.PageResult;
import com.banking.customer.domain.model.Customer;

public final class GetCustomerUseCase {

    private static final int MAX_PAGE_SIZE = 100;

    private final CustomerRepositoryPort customerRepository;

    public GetCustomerUseCase(CustomerRepositoryPort customerRepository) {
        this.customerRepository = customerRepository;
    }

    public Customer getById(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new CustomerNotFoundException(id));
    }

    public PageResult<Customer> list(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(MAX_PAGE_SIZE, Math.max(1, size));
        return customerRepository.findAll(safePage, safeSize);
    }
}
