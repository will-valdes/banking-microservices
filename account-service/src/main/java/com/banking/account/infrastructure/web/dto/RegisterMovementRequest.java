package com.banking.account.infrastructure.web.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record RegisterMovementRequest(
        @NotBlank String accountNumber,
        @NotNull BigDecimal amount) {

    @AssertTrue(message = "amount must not be zero")
    public boolean hasNonZeroAmount() {
        return amount == null || amount.signum() != 0;
    }
}
