package com.banking.account.domain.model;

import com.banking.account.domain.exception.InvalidMovementException;

import java.time.Instant;

public final class Movement {

    private final Long id;
    private final Long accountId;
    private final Instant date;
    private final MovementType movementType;
    private final Money amount;
    private final Money balance;

    private Movement(
            Long id,
            Long accountId,
            Instant date,
            MovementType movementType,
            Money amount,
            Money balance) {
        this.id = id;
        this.accountId = requireAccountId(accountId);
        this.date = requireDate(date);
        this.movementType = requireMovementType(movementType);
        this.amount = requireAmount(amount, movementType);
        this.balance = requireBalance(balance);
    }

    public static Movement create(
            Long id,
            Long accountId,
            Instant date,
            MovementType movementType,
            Money amount,
            Money balance) {
        return new Movement(id, accountId, date, movementType, amount, balance);
    }

    public static Movement reconstitute(
            Long id,
            Long accountId,
            Instant date,
            MovementType movementType,
            Money amount,
            Money balance) {
        return new Movement(id, accountId, date, movementType, amount, balance);
    }

    public Long id() {
        return id;
    }

    public Long accountId() {
        return accountId;
    }

    public Instant date() {
        return date;
    }

    public MovementType movementType() {
        return movementType;
    }

    public Money amount() {
        return amount;
    }

    public Money balance() {
        return balance;
    }

    private static Long requireAccountId(Long accountId) {
        if (accountId == null || accountId <= 0) {
            throw new InvalidMovementException("account ID must be positive");
        }
        return accountId;
    }

    private static Instant requireDate(Instant date) {
        if (date == null) {
            throw new InvalidMovementException("date must not be null");
        }
        return date;
    }

    private static MovementType requireMovementType(MovementType movementType) {
        if (movementType == null) {
            throw new InvalidMovementException("movement type must not be null");
        }
        return movementType;
    }

    private static Money requireAmount(Money amount, MovementType movementType) {
        if (amount == null) {
            throw new InvalidMovementException("amount must not be null");
        }
        if (amount.isZero()) {
            throw new InvalidMovementException("amount must not be zero");
        }
        if (movementType == MovementType.DEPOSIT && !amount.isPositive()) {
            throw new InvalidMovementException("deposit amount must be positive");
        }
        if (movementType == MovementType.WITHDRAWAL && !amount.isNegative()) {
            throw new InvalidMovementException("withdrawal amount must be negative");
        }
        return amount;
    }

    private static Money requireBalance(Money balance) {
        if (balance == null) {
            throw new InvalidMovementException("balance must not be null");
        }
        if (balance.isNegative()) {
            throw new InvalidMovementException("balance must not be negative");
        }
        return balance;
    }
}
