package com.banking.account.domain.exception;

public final class InactiveAccountException extends DomainException {

    public InactiveAccountException(Long accountId) {
        super("Account is inactive: " + accountId);
    }
}
