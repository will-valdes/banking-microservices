package com.banking.account.infrastructure.web.dto;

import com.banking.account.domain.model.AccountType;
import jakarta.validation.constraints.NotNull;

public record UpdateAccountRequest(
        @NotNull AccountType accountType,
        @NotNull Boolean status) {
}
