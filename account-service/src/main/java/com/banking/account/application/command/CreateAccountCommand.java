package com.banking.account.application.command;

import com.banking.account.domain.model.AccountType;

import java.math.BigDecimal;

public record CreateAccountCommand(
        String accountNumber,
        AccountType accountType,
        BigDecimal initialBalance,
        Long customerId) {
}
