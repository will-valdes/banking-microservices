package com.banking.account.infrastructure.transaction;

import com.banking.account.application.command.PatchAccountCommand;
import com.banking.account.application.command.UpdateAccountCommand;
import com.banking.account.application.usecase.UpdateAccountUseCase;
import com.banking.account.application.port.out.AccountRepositoryPort;
import com.banking.account.domain.model.Account;
import org.springframework.transaction.annotation.Transactional;

public class TransactionalUpdateAccountUseCase extends UpdateAccountUseCase {

    public TransactionalUpdateAccountUseCase(AccountRepositoryPort accountRepository) {
        super(accountRepository);
    }

    @Override
    @Transactional
    public Account update(UpdateAccountCommand command) {
        return super.update(command);
    }

    @Override
    @Transactional
    public Account patch(PatchAccountCommand command) {
        return super.patch(command);
    }
}
