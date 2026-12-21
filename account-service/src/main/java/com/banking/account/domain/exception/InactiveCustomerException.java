package com.banking.account.domain.exception;

public final class InactiveCustomerException extends DomainException {

    public InactiveCustomerException(Long customerId) {
        super("Customer is inactive or does not own this account: " + customerId);
    }
}
