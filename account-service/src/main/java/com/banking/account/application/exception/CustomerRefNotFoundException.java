package com.banking.account.application.exception;

public final class CustomerRefNotFoundException extends RuntimeException {

    public CustomerRefNotFoundException(Long customerId) {
        super("Customer reference not found: " + customerId);
    }
}
