package com.banking.account.domain.model;

import com.banking.account.domain.exception.InvalidValueObjectException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public record Money(BigDecimal amount) {

    public static final Money ZERO = new Money(BigDecimal.ZERO);

    public Money {
        if (amount == null) {
            throw new InvalidValueObjectException("amount must not be null");
        }
        amount = amount.setScale(2, RoundingMode.HALF_UP);
    }

    public static Money of(BigDecimal amount) {
        return new Money(amount);
    }

    public static Money of(String amount) {
        if (amount == null) {
            throw new InvalidValueObjectException("amount must not be null");
        }
        try {
            return new Money(new BigDecimal(amount));
        } catch (NumberFormatException exception) {
            throw new InvalidValueObjectException("amount must be a valid decimal number");
        }
    }

    public Money add(Money other) {
        return new Money(amount.add(requireOther(other).amount));
    }

    public Money subtract(Money other) {
        return new Money(amount.subtract(requireOther(other).amount));
    }

    public Money negate() {
        return new Money(amount.negate());
    }

    public boolean isNegative() {
        return amount.signum() < 0;
    }

    public boolean isZero() {
        return amount.signum() == 0;
    }

    public boolean isPositive() {
        return amount.signum() > 0;
    }

    public boolean isGreaterThanOrEqualTo(Money other) {
        return amount.compareTo(requireOther(other).amount) >= 0;
    }

    private static Money requireOther(Money other) {
        return Objects.requireNonNull(other, "other money must not be null");
    }

    @Override
    public boolean equals(Object other) {
        return this == other
                || other instanceof Money money && amount.compareTo(money.amount) == 0;
    }

    @Override
    public int hashCode() {
        return amount.stripTrailingZeros().hashCode();
    }
}
