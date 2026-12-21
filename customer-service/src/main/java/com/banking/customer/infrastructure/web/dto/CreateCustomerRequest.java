package com.banking.customer.infrastructure.web.dto;

import com.banking.customer.domain.model.Gender;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateCustomerRequest(
        @NotBlank String name,
        @NotNull Gender gender,
        @Min(0) int age,
        @NotBlank String identification,
        @NotBlank String address,
        @NotBlank String phone,
        @NotBlank @Size(min = 4) String password) {
}
