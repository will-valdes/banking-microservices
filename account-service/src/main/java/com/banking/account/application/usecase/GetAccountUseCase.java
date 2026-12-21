package com.banking.account.application.usecase;

import com.banking.account.application.exception.AccountNotFoundException;
import com.banking.account.application.port.out.AccountRepositoryPort;
import com.banking.account.application.port.out.PageResult;
import com.banking.account.domain.model.Account;

public final class GetAccountUseCase {

    private static final int MAX_PAGE_SIZE = 100;
    private final AccountRepositoryPort accountRepository;

    public GetAccountUseCase(AccountRepositoryPort accountRepository) {
        this.accountRepository = accountRepository;
    }

    public Account getById(Long id) {
        return accountRepository.findById(id).orElseThrow(() -> new AccountNotFoundException(id));
    }

    public PageResult<Account> list(int page, int size) {
        return accountRepository.findAll(Math.max(0, page), Math.min(MAX_PAGE_SIZE, Math.max(1, size)));
    }
}
