package com.banking.account.domain.model;

import com.banking.account.domain.exception.InvalidMovementException;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertThrows;

class MovementTest {

    private static final Instant DATE = Instant.parse("2026-02-01T10:00:00Z");

    @Test
    void acceptsValidDepositAndWithdrawal() {
        Movement.create(1L, 10L, DATE, MovementType.DEPOSIT,
                Money.of("5.00"), Money.of("15.00"));
        Movement.create(2L, 10L, DATE, MovementType.WITHDRAWAL,
                Money.of("-5.00"), Money.of("5.00"));
    }

    @Test
    void rejectsNullFields() {
        assertThrows(InvalidMovementException.class,
                () -> Movement.create(1L, 10L, null, MovementType.DEPOSIT,
                        Money.of("5"), Money.of("15")));
        assertThrows(InvalidMovementException.class,
                () -> Movement.create(1L, 10L, DATE, null,
                        Money.of("5"), Money.of("15")));
        assertThrows(InvalidMovementException.class,
                () -> Movement.create(1L, 10L, DATE, MovementType.DEPOSIT,
                        null, Money.of("15")));
        assertThrows(InvalidMovementException.class,
                () -> Movement.create(1L, 10L, DATE, MovementType.DEPOSIT,
                        Money.of("5"), null));
    }

    @Test
    void rejectsZeroAmountAndNegativeResultingBalance() {
        assertThrows(InvalidMovementException.class,
                () -> Movement.create(1L, 10L, DATE, MovementType.DEPOSIT,
                        Money.ZERO, Money.of("15")));
        assertThrows(InvalidMovementException.class,
                () -> Movement.create(1L, 10L, DATE, MovementType.WITHDRAWAL,
                        Money.of("-5"), Money.of("-1")));
    }

    @Test
    void rejectsAmountSignThatDoesNotMatchMovementType() {
        assertThrows(InvalidMovementException.class,
                () -> Movement.create(1L, 10L, DATE, MovementType.DEPOSIT,
                        Money.of("-5"), Money.of("5")));
        assertThrows(InvalidMovementException.class,
                () -> Movement.create(1L, 10L, DATE, MovementType.WITHDRAWAL,
                        Money.of("5"), Money.of("5")));
    }
}
