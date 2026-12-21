package com.banking.account.domain.model;

import com.banking.account.domain.exception.InvalidValueObjectException;

public record AccountNumber(String value) {

    private static final int MAX_LENGTH = 30;

    public AccountNumber {
        if (value == null) {
            throw new InvalidValueObjectException("account number must not be null");
        }
        value = value.trim();
        if (value.isEmpty()) {
            throw new InvalidValueObjectException("account number must not be blank");
        }
        if (value.length() > MAX_LENGTH) {
            throw new InvalidValueObjectException("account number must not exceed 30 characters");
        }
    }
}
