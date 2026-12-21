package com.banking.account.infrastructure.persistence.adapter;

import com.banking.account.application.port.out.AccountRepositoryPort;
import com.banking.account.application.port.out.PageResult;
import com.banking.account.domain.model.Account;
import com.banking.account.domain.model.AccountNumber;
import com.banking.account.infrastructure.persistence.entity.AccountEntity;
import com.banking.account.infrastructure.persistence.repository.AccountJpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public class AccountRepositoryAdapter implements AccountRepositoryPort {

    private final AccountJpaRepository repository;
    private final AccountPersistenceMapper mapper;

    public AccountRepositoryAdapter(AccountJpaRepository repository, AccountPersistenceMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public Account save(Account account) {
        AccountEntity saved = repository.save(mapper.toEntity(account));
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<Account> findById(Long id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<Account> findByAccountNumber(AccountNumber accountNumber) {
        return repository.findByAccountNumber(accountNumber.value()).map(mapper::toDomain);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<Account> findByAccountNumberForUpdate(AccountNumber accountNumber) {
        return repository.findByAccountNumberForUpdate(accountNumber.value()).map(mapper::toDomain);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<Account> findByIdForUpdate(Long id) {
        return repository.findByIdForUpdate(id).map(mapper::toDomain);
    }

    @Override
    public boolean existsByAccountNumber(AccountNumber accountNumber) {
        return repository.existsByAccountNumber(accountNumber.value());
    }

    @Override
    public List<Account> findByCustomerId(Long customerId) {
        return repository.findByCustomerId(customerId).stream().map(mapper::toDomain).toList();
    }

    @Override
    public PageResult<Account> findAll(int page, int size) {
        Page<AccountEntity> result = repository.findAll(PageRequest.of(page, size));
        return new PageResult<>(
                result.getContent().stream().map(mapper::toDomain).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages());
    }
}
