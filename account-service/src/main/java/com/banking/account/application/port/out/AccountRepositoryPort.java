package com.banking.account.application.port.out;

import com.banking.account.domain.model.Account;
import com.banking.account.domain.model.AccountNumber;

import java.util.List;
import java.util.Optional;

public interface AccountRepositoryPort {

    Account save(Account account);

    Optional<Account> findById(Long id);

    Optional<Account> findByAccountNumber(AccountNumber accountNumber);

    Optional<Account> findByAccountNumberForUpdate(AccountNumber accountNumber);

    Optional<Account> findByIdForUpdate(Long id);

    boolean existsByAccountNumber(AccountNumber accountNumber);

    List<Account> findByCustomerId(Long customerId);

    PageResult<Account> findAll(int page, int size);
}
