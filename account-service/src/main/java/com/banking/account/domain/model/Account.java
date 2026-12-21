package com.banking.account.domain.model;

import com.banking.account.domain.exception.DomainException;
import com.banking.account.domain.exception.InactiveAccountException;
import com.banking.account.domain.exception.InactiveCustomerException;
import com.banking.account.domain.exception.InsufficientBalanceException;
import com.banking.account.domain.exception.InvalidMovementException;
import com.banking.account.domain.exception.InvalidValueObjectException;
import com.banking.account.domain.exception.MovementNotEditableException;

import java.time.Instant;

public final class Account {

    private final Long id;
    private final AccountNumber accountNumber;
    private AccountType accountType;
    private final Money initialBalance;
    private Money currentBalance;
    private boolean status;
    private final Long customerId;

    private Account(
            Long id,
            AccountNumber accountNumber,
            AccountType accountType,
            Money initialBalance,
            Money currentBalance,
            boolean status,
            Long customerId) {
        if (id == null || id <= 0) {
            throw new DomainException("account ID must be positive");
        }
        if (accountNumber == null) {
            throw new InvalidValueObjectException("account number must not be null");
        }
        if (accountType == null) {
            throw new DomainException("account type must not be null");
        }
        if (initialBalance == null || initialBalance.isNegative()) {
            throw new InvalidValueObjectException("initial balance must not be negative or null");
        }
        if (currentBalance == null || currentBalance.isNegative()) {
            throw new InvalidValueObjectException("current balance must not be negative or null");
        }
        if (customerId == null || customerId <= 0) {
            throw new DomainException("customer ID must be positive");
        }
        this.id = id;
        this.accountNumber = accountNumber;
        this.accountType = accountType;
        this.initialBalance = initialBalance;
        this.currentBalance = currentBalance;
        this.status = status;
        this.customerId = customerId;
    }

    public static Account create(
            Long id,
            AccountNumber accountNumber,
            AccountType accountType,
            Money initialBalance,
            Long customerId,
            CustomerRef customerRef) {
        requireActiveCustomer(customerId, customerRef);
        Account account = new Account(
                id, accountNumber, accountType, initialBalance, initialBalance, true, customerId);
        return account;
    }

    public static Account reconstitute(
            Long id,
            AccountNumber accountNumber,
            AccountType accountType,
            Money initialBalance,
            Money currentBalance,
            boolean status,
            Long customerId) {
        return new Account(id, accountNumber, accountType, initialBalance,
                currentBalance, status, customerId);
    }

    public Long id() {
        return id;
    }

    public AccountNumber accountNumber() {
        return accountNumber;
    }

    public AccountType accountType() {
        return accountType;
    }

    public Money initialBalance() {
        return initialBalance;
    }

    public Money currentBalance() {
        return currentBalance;
    }

    public boolean status() {
        return status;
    }

    public Long customerId() {
        return customerId;
    }

    public Movement registerMovement(Money signedAmount, Instant occurredAt, CustomerRef customerRef) {
        requireActiveAccount();
        requireActiveCustomer(customerRef);
        if (signedAmount == null || signedAmount.isZero()) {
            throw new InvalidMovementException("movement amount must not be null or zero");
        }
        if (occurredAt == null) {
            throw new InvalidMovementException("movement date must not be null");
        }

        Money newBalance = currentBalance.add(signedAmount);
        if (newBalance.isNegative()) {
            throw new InsufficientBalanceException();
        }
        MovementType movementType = signedAmount.isPositive()
                ? MovementType.DEPOSIT
                : MovementType.WITHDRAWAL;
        Movement movement = Movement.create(null, id, occurredAt, movementType, signedAmount, newBalance);
        currentBalance = newBalance;
        return movement;
    }

    public Movement correctLatestMovement(
            Movement latestMovement,
            Money newSignedAmount,
            Instant occurredAt,
            boolean isLatest) {
        if (!isLatest) {
            throw new MovementNotEditableException();
        }
        if (latestMovement == null || !id.equals(latestMovement.accountId())) {
            throw new MovementNotEditableException();
        }
        if (newSignedAmount == null || newSignedAmount.isZero()) {
            throw new InvalidMovementException("movement amount must not be null or zero");
        }
        if (occurredAt == null) {
            throw new InvalidMovementException("movement date must not be null");
        }

        Money previousBalance = currentBalance.subtract(latestMovement.amount());
        Money recalculatedBalance = previousBalance.add(newSignedAmount);
        if (recalculatedBalance.isNegative()) {
            throw new InsufficientBalanceException();
        }
        MovementType movementType = newSignedAmount.isPositive()
                ? MovementType.DEPOSIT
                : MovementType.WITHDRAWAL;
        Movement correctedMovement = Movement.create(
                latestMovement.id(), id, occurredAt, movementType, newSignedAmount, recalculatedBalance);
        currentBalance = recalculatedBalance;
        return correctedMovement;
    }

    public void updateType(AccountType newType) {
        if (newType == null) {
            throw new DomainException("account type must not be null");
        }
        accountType = newType;
    }

    public void changeStatus(boolean status) {
        this.status = status;
    }

    private void requireActiveAccount() {
        if (!status) {
            throw new InactiveAccountException(id);
        }
    }

    private void requireActiveCustomer(CustomerRef customerRef) {
        requireActiveCustomer(customerId, customerRef);
    }

    private static void requireActiveCustomer(Long customerId, CustomerRef customerRef) {
        if (customerRef == null || !customerRef.isActive()
                || !customerId.equals(customerRef.customerId())) {
            throw new InactiveCustomerException(customerId);
        }
    }
}
