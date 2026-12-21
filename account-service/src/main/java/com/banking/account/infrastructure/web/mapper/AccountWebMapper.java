package com.banking.account.infrastructure.web.mapper;

import com.banking.account.application.command.CreateAccountCommand;
import com.banking.account.application.command.PatchAccountCommand;
import com.banking.account.application.command.UpdateAccountCommand;
import com.banking.account.application.port.out.PageResult;
import com.banking.account.domain.model.Account;
import com.banking.account.infrastructure.web.dto.AccountResponse;
import com.banking.account.infrastructure.web.dto.CreateAccountRequest;
import com.banking.account.infrastructure.web.dto.PageResponse;
import com.banking.account.infrastructure.web.dto.PatchAccountRequest;
import com.banking.account.infrastructure.web.dto.UpdateAccountRequest;
import org.springframework.stereotype.Component;

@Component
public class AccountWebMapper {

    public CreateAccountCommand toCommand(CreateAccountRequest request) {
        return new CreateAccountCommand(
                request.accountNumber(), request.accountType(), request.initialBalance(), request.customerId());
    }

    public UpdateAccountCommand toCommand(Long id, UpdateAccountRequest request) {
        return new UpdateAccountCommand(id, request.accountType(), request.status());
    }

    public PatchAccountCommand toCommand(Long id, PatchAccountRequest request) {
        return new PatchAccountCommand(id, request.accountType(), request.status());
    }

    public AccountResponse toResponse(Account account) {
        return new AccountResponse(
                account.id(),
                account.accountNumber().value(),
                account.accountType(),
                account.initialBalance().amount(),
                account.currentBalance().amount(),
                account.status(),
                account.customerId());
    }

    public PageResponse<AccountResponse> toResponse(PageResult<Account> page) {
        return new PageResponse<>(
                page.content().stream().map(this::toResponse).toList(),
                page.page(), page.size(), page.totalElements(), page.totalPages());
    }
}
