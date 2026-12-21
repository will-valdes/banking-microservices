package com.banking.account.domain.exception;

public final class MovementNotEditableException extends DomainException {

    public MovementNotEditableException() {
        super("Only the latest movement can be edited");
    }
}
