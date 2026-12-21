package com.banking.account.infrastructure.web.dto;

import com.banking.account.domain.model.AccountType;

import java.math.BigDecimal;

public record AccountResponse(
        Long id,
        String accountNumber,
        AccountType accountType,
        BigDecimal initialBalance,
        BigDecimal currentBalance,
        boolean status,
        Long customerId) {
}
