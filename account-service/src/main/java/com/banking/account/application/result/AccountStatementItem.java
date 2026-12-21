package com.banking.account.application.result;

import com.banking.account.domain.model.AccountType;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AccountStatementItem(
        LocalDate date,
        String customerName,
        String accountNumber,
        AccountType accountType,
        BigDecimal initialBalance,
        boolean accountStatus,
        BigDecimal movementAmount,
        BigDecimal availableBalance) {
}
