package com.banking.customer.application.command;

import com.banking.customer.domain.model.Gender;

public record UpdateCustomerCommand(
        Long id,
        String name,
        Gender gender,
        int age,
        String address,
        String phone) {
}
