package com.banking.account.application.command;

import com.banking.account.domain.model.AccountType;

public record UpdateAccountCommand(Long id, AccountType accountType, boolean status) {
}
