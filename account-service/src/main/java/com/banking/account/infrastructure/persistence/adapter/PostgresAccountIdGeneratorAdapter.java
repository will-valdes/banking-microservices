package com.banking.account.infrastructure.persistence.adapter;

import com.banking.account.application.port.out.AccountIdGeneratorPort;
import com.banking.account.infrastructure.persistence.repository.AccountJpaRepository;
import org.springframework.stereotype.Component;

@Component
public class PostgresAccountIdGeneratorAdapter implements AccountIdGeneratorPort {

    private final AccountJpaRepository repository;

    public PostgresAccountIdGeneratorAdapter(AccountJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Long nextId() {
        return repository.nextAccountId();
    }
}
