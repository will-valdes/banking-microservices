package com.banking.customer.infrastructure.persistence.adapter;

import com.banking.customer.application.port.out.CustomerRepositoryPort;
import com.banking.customer.application.port.out.PageResult;
import com.banking.customer.domain.model.Customer;
import com.banking.customer.infrastructure.persistence.entity.CustomerEntity;
import com.banking.customer.infrastructure.persistence.repository.CustomerJpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class CustomerRepositoryAdapter implements CustomerRepositoryPort {

    private final CustomerJpaRepository customerJpaRepository;
    private final CustomerPersistenceMapper mapper;

    public CustomerRepositoryAdapter(
            CustomerJpaRepository customerJpaRepository,
            CustomerPersistenceMapper mapper) {
        this.customerJpaRepository = customerJpaRepository;
        this.mapper = mapper;
    }

    @Override
    public Customer save(Customer customer) {
        CustomerEntity entity = mapper.toEntity(customer);
        customerJpaRepository.save(entity);
        return customer;
    }

    @Override
    public Optional<Customer> findById(Long id) {
        return customerJpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public boolean existsByIdentification(String identification) {
        return customerJpaRepository.existsByIdentification(identification);
    }

    @Override
    public PageResult<Customer> findAll(int page, int size) {
        Page<CustomerEntity> result = customerJpaRepository.findAll(PageRequest.of(page, size));
        return new PageResult<>(
                result.getContent().stream().map(mapper::toDomain).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages());
    }
}
