package com.banking.account.infrastructure.persistence.adapter;

import com.banking.account.application.port.out.CustomerRefRepositoryPort;
import com.banking.account.domain.model.CustomerRef;
import com.banking.account.infrastructure.persistence.repository.CustomerRefJpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class CustomerRefRepositoryAdapter implements CustomerRefRepositoryPort {

    private final CustomerRefJpaRepository repository;
    private final CustomerRefPersistenceMapper mapper;

    public CustomerRefRepositoryAdapter(
            CustomerRefJpaRepository repository, CustomerRefPersistenceMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public Optional<CustomerRef> findByCustomerId(Long customerId) {
        return repository.findById(customerId).map(mapper::toDomain);
    }

    @Override
    public CustomerRef save(CustomerRef customerRef) {
        return mapper.toDomain(repository.save(mapper.toEntity(customerRef)));
    }
}
