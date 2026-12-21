package com.banking.customer.infrastructure.web.dto;

import com.banking.customer.domain.model.Gender;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UpdateCustomerRequest(
        @NotBlank String name,
        @NotNull Gender gender,
        @Min(0) int age,
        @NotBlank String address,
        @NotBlank String phone) {
}
