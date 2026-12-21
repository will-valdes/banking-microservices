package com.banking.customer.application.command;

public record PatchCustomerCommand(Long id, String address, String phone) {
}
