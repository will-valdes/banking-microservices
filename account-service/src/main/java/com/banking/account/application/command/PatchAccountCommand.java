package com.banking.account.application.command;

import com.banking.account.domain.model.AccountType;

public record PatchAccountCommand(Long id, AccountType accountType, Boolean status) {
}
