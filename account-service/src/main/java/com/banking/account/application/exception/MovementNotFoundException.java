package com.banking.account.application.exception;

public final class MovementNotFoundException extends RuntimeException {

    public MovementNotFoundException(Long movementId) {
        super("Movement not found: " + movementId);
    }
}
