package com.banking.account.application.usecase;

import com.banking.account.application.command.PatchAccountCommand;
import com.banking.account.application.command.UpdateAccountCommand;
import com.banking.account.application.exception.AccountNotFoundException;
import com.banking.account.application.port.out.AccountRepositoryPort;
import com.banking.account.domain.model.Account;

public class UpdateAccountUseCase {

    private final AccountRepositoryPort accountRepository;

    public UpdateAccountUseCase(AccountRepositoryPort accountRepository) {
        this.accountRepository = accountRepository;
    }

    public Account update(UpdateAccountCommand command) {
        Account account = findAccount(command.id());
        account.updateType(command.accountType());
        account.changeStatus(command.status());
        return accountRepository.save(account);
    }

    public Account patch(PatchAccountCommand command) {
        if (command.accountType() == null && command.status() == null) {
            throw new IllegalArgumentException("At least one account field must be provided");
        }
        Account account = findAccount(command.id());
        if (command.accountType() != null) {
            account.updateType(command.accountType());
        }
        if (command.status() != null) {
            account.changeStatus(command.status());
        }
        return accountRepository.save(account);
    }

    private Account findAccount(Long id) {
        return accountRepository.findById(id).orElseThrow(() -> new AccountNotFoundException(id));
    }
}
