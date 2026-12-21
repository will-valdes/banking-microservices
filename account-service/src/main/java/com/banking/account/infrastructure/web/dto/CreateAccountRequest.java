package com.banking.account.infrastructure.web.dto;

import com.banking.account.domain.model.AccountType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateAccountRequest(
        @NotBlank @Size(max = 30) String accountNumber,
        @NotNull AccountType accountType,
        @NotNull @DecimalMin("0.00") BigDecimal initialBalance,
        @NotNull @Positive Long customerId) {
}
