package com.banking.customer.application.exception;

public final class DuplicateIdentificationException extends RuntimeException {

    public DuplicateIdentificationException(String identification) {
        super("Customer identification already exists: " + identification);
    }
}
