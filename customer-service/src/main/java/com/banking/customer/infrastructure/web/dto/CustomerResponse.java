package com.banking.customer.infrastructure.web.dto;

import com.banking.customer.domain.model.Gender;

public record CustomerResponse(
        Long id,
        String name,
        Gender gender,
        int age,
        String identification,
        String address,
        String phone,
        boolean status,
        long version) {
}
