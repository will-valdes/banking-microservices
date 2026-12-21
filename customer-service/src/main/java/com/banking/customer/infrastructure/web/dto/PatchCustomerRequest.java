package com.banking.customer.infrastructure.web.dto;

import jakarta.validation.constraints.AssertTrue;

public record PatchCustomerRequest(String address, String phone) {

    @AssertTrue(message = "At least one contact field must be provided and non-blank")
    public boolean hasValidContactInfo() {
        boolean hasAddress = address != null && !address.isBlank();
        boolean hasPhone = phone != null && !phone.isBlank();
        boolean addressIsValid = address == null || hasAddress;
        boolean phoneIsValid = phone == null || hasPhone;
        return (hasAddress || hasPhone) && addressIsValid && phoneIsValid;
    }
}
