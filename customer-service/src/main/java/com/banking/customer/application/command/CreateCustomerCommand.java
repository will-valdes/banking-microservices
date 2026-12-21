package com.banking.customer.application.command;

import com.banking.customer.domain.model.Gender;

public record CreateCustomerCommand(
        String name,
        Gender gender,
        int age,
        String identification,
        String address,
        String phone,
        String rawPassword) {
}
