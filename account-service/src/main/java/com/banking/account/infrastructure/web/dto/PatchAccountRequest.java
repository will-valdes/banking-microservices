package com.banking.account.infrastructure.web.dto;

import com.banking.account.domain.model.AccountType;
import jakarta.validation.constraints.AssertTrue;

public record PatchAccountRequest(AccountType accountType, Boolean status) {

    @AssertTrue(message = "At least one account field must be provided")
    public boolean hasChanges() {
        return accountType != null || status != null;
    }
}
