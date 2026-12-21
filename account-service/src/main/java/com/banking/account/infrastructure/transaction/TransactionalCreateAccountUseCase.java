package com.banking.account.infrastructure.transaction;

import com.banking.account.application.command.CreateAccountCommand;
import com.banking.account.application.usecase.CreateAccountUseCase;
import com.banking.account.application.port.out.AccountIdGeneratorPort;
import com.banking.account.application.port.out.AccountRepositoryPort;
import com.banking.account.application.port.out.CustomerRefRepositoryPort;
import com.banking.account.domain.model.Account;
import org.springframework.transaction.annotation.Transactional;

public class TransactionalCreateAccountUseCase extends CreateAccountUseCase {

    public TransactionalCreateAccountUseCase(
            AccountRepositoryPort accountRepository,
            CustomerRefRepositoryPort customerRefRepository,
            AccountIdGeneratorPort accountIdGenerator) {
        super(accountRepository, customerRefRepository, accountIdGenerator);
    }

    @Override
    @Transactional
    public Account create(CreateAccountCommand command) {
        return super.create(command);
    }
}
