package com.banking.account.domain.model;

import com.banking.account.domain.exception.InvalidValueObjectException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MoneyTest {

    @Test
    void normalizesToTwoDecimalPlacesUsingHalfUpRounding() {
        assertEquals(new BigDecimal("1.24"), Money.of("1.235").amount());
        assertEquals(new BigDecimal("1.23"), Money.of("1.234").amount());
        assertEquals(new BigDecimal("-1.24"), Money.of("-1.235").amount());
    }

    @Test
    void rejectsNullAmount() {
        assertThrows(InvalidValueObjectException.class, () -> new Money(null));
        assertThrows(InvalidValueObjectException.class, () -> Money.of((BigDecimal) null));
    }

    @Test
    void zeroConstantHasTwoDecimalPlaces() {
        assertEquals(new BigDecimal("0.00"), Money.ZERO.amount());
        assertTrue(Money.ZERO.isZero());
    }

    @Test
    void supportsArithmeticAndSignComparisons() {
        Money amount = Money.of("12.50");

        assertEquals(Money.of("15.00"), amount.add(Money.of("2.50")));
        assertEquals(Money.of("10.00"), amount.subtract(Money.of("2.50")));
        assertEquals(Money.of("-12.50"), amount.negate());
        assertTrue(Money.of("-0.01").isNegative());
        assertFalse(Money.ZERO.isNegative());
        assertTrue(Money.ZERO.isZero());
        assertTrue(amount.isPositive());
        assertFalse(Money.ZERO.isPositive());
        assertTrue(amount.isGreaterThanOrEqualTo(Money.of("12.50")));
        assertFalse(Money.of("12.49").isGreaterThanOrEqualTo(amount));
    }

    @Test
    void equalityDoesNotDependOnInputScale() {
        assertEquals(Money.of("100.0"), Money.of("100.00"));
    }
}
