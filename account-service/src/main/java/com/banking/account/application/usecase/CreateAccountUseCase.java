package com.banking.account.application.usecase;

import com.banking.account.application.command.CreateAccountCommand;
import com.banking.account.application.exception.CustomerRefNotFoundException;
import com.banking.account.application.exception.DuplicateAccountNumberException;
import com.banking.account.application.port.out.AccountIdGeneratorPort;
import com.banking.account.application.port.out.AccountRepositoryPort;
import com.banking.account.application.port.out.CustomerRefRepositoryPort;
import com.banking.account.domain.exception.InactiveCustomerException;
import com.banking.account.domain.model.Account;
import com.banking.account.domain.model.AccountNumber;
import com.banking.account.domain.model.CustomerRef;
import com.banking.account.domain.model.Money;

public class CreateAccountUseCase {

    private final AccountRepositoryPort accountRepository;
    private final CustomerRefRepositoryPort customerRefRepository;
    private final AccountIdGeneratorPort accountIdGenerator;

    public CreateAccountUseCase(
            AccountRepositoryPort accountRepository,
            CustomerRefRepositoryPort customerRefRepository,
            AccountIdGeneratorPort accountIdGenerator) {
        this.accountRepository = accountRepository;
        this.customerRefRepository = customerRefRepository;
        this.accountIdGenerator = accountIdGenerator;
    }

    public Account create(CreateAccountCommand command) {
        CustomerRef customerRef = customerRefRepository.findByCustomerId(command.customerId())
                .orElseThrow(() -> new CustomerRefNotFoundException(command.customerId()));
        if (!customerRef.isActive()) {
            throw new InactiveCustomerException(command.customerId());
        }
        AccountNumber accountNumber = new AccountNumber(command.accountNumber());
        if (accountRepository.existsByAccountNumber(accountNumber)) {
            throw new DuplicateAccountNumberException(accountNumber.value());
        }

        Account account = Account.create(
                accountIdGenerator.nextId(),
                accountNumber,
                command.accountType(),
                Money.of(command.initialBalance()),
                command.customerId(),
                customerRef);
        return accountRepository.save(account);
    }
}
