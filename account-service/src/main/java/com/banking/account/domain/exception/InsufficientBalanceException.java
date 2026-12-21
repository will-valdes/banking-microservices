package com.banking.account.domain.exception;

public final class InsufficientBalanceException extends DomainException {

    public InsufficientBalanceException() {
        super("Saldo no disponible");
    }
}
