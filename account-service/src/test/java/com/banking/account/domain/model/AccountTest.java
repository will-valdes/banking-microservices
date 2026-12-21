package com.banking.account.domain.model;

import com.banking.account.domain.exception.InactiveAccountException;
import com.banking.account.domain.exception.InactiveCustomerException;
import com.banking.account.domain.exception.InsufficientBalanceException;
import com.banking.account.domain.exception.InvalidMovementException;
import com.banking.account.domain.exception.InvalidValueObjectException;
import com.banking.account.domain.exception.MovementNotEditableException;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AccountTest {

    private static final Instant NOW = Instant.parse("2026-02-01T10:00:00Z");
    private static final CustomerRef ACTIVE_CUSTOMER =
            new CustomerRef(7L, "Taylor Reed", true, 1L, "event-1", NOW);

    @Test
    void createsActiveAccountWithInitialBalance() {
        Account account = Account.create(10L, new AccountNumber("478758"), AccountType.AHORROS,
                Money.of("100.00"), 7L, ACTIVE_CUSTOMER);

        assertEquals(Money.of("100.00"), account.initialBalance());
        assertEquals(Money.of("100.00"), account.currentBalance());
        assertTrue(account.status());
        assertEquals(7L, account.customerId());
    }

    @Test
    void rejectsNegativeInitialBalanceAndInactiveCustomer() {
        assertThrows(InvalidValueObjectException.class,
                () -> Account.create(10L, new AccountNumber("478758"), AccountType.AHORROS,
                        Money.of("-1"), 7L, ACTIVE_CUSTOMER));
        CustomerRef inactive = new CustomerRef(7L, "Taylor Reed", false, 2L, "event-2", NOW);
        assertThrows(InactiveCustomerException.class,
                () -> Account.create(10L, new AccountNumber("478758"), AccountType.AHORROS,
                        Money.of("10"), 7L, inactive));
    }

    @Test
    void registeringDepositIncreasesBalanceAndReturnsMovement() {
        Account account = account();

        Movement movement = account.registerMovement(Money.of("25.00"), NOW, ACTIVE_CUSTOMER);

        assertEquals(MovementType.DEPOSIT, movement.movementType());
        assertEquals(Money.of("25.00"), movement.amount());
        assertEquals(Money.of("125.00"), movement.balance());
        assertEquals(Money.of("125.00"), account.currentBalance());
        assertEquals(10L, movement.accountId());
        assertEquals(NOW, movement.date());
    }

    @Test
    void registeringWithdrawalDecreasesBalanceAndReturnsMovement() {
        Account account = account();

        Movement movement = account.registerMovement(Money.of("-30.00"), NOW, ACTIVE_CUSTOMER);

        assertEquals(MovementType.WITHDRAWAL, movement.movementType());
        assertEquals(Money.of("-30.00"), movement.amount());
        assertEquals(Money.of("70.00"), movement.balance());
        assertEquals(Money.of("70.00"), account.currentBalance());
    }

    @Test
    void withdrawalOverBalanceHasRequiredErrorAndLeavesBalanceUnchanged() {
        Account account = account();

        InsufficientBalanceException exception = assertThrows(InsufficientBalanceException.class,
                () -> account.registerMovement(Money.of("-101"), NOW, ACTIVE_CUSTOMER));

        assertEquals("Saldo no disponible", exception.getMessage());
        assertEquals(Money.of("100.00"), account.currentBalance());
    }

    @Test
    void cannotMoveFundsOnInactiveAccountOrForInactiveOrDifferentCustomer() {
        Account account = account();
        account.changeStatus(false);
        assertThrows(InactiveAccountException.class,
                () -> account.registerMovement(Money.of("1"), NOW, ACTIVE_CUSTOMER));

        account.changeStatus(true);
        CustomerRef inactive = new CustomerRef(7L, "Taylor Reed", false, 2L, "event-2", NOW);
        assertThrows(InactiveCustomerException.class,
                () -> account.registerMovement(Money.of("1"), NOW, inactive));

        CustomerRef anotherCustomer = new CustomerRef(8L, "Morgan Lee", true, 1L, "event-3", NOW);
        assertThrows(InactiveCustomerException.class,
                () -> account.registerMovement(Money.of("1"), NOW, anotherCustomer));
    }

    @Test
    void rejectsZeroAmountMovementWithoutChangingBalance() {
        Account account = account();

        assertThrows(InvalidMovementException.class,
                () -> account.registerMovement(Money.ZERO, NOW, ACTIVE_CUSTOMER));

        assertEquals(Money.of("100"), account.currentBalance());
    }

    @Test
    void correctsLatestMovementAndRecalculatesResultingBalance() {
        Account account = account();
        Movement previous = account.registerMovement(Money.of("-20"), NOW, ACTIVE_CUSTOMER);
        Movement latest = account.registerMovement(Money.of("10"), NOW.plusSeconds(1), ACTIVE_CUSTOMER);

        Movement corrected = account.correctLatestMovement(
                latest, Money.of("-15"), NOW.plusSeconds(2), true);

        assertEquals(previous.balance(), Money.of("80.00"));
        assertEquals(Money.of("-15"), corrected.amount());
        assertEquals(MovementType.WITHDRAWAL, corrected.movementType());
        assertEquals(Money.of("65"), corrected.balance());
        assertEquals(Money.of("65"), account.currentBalance());
        assertEquals(latest.id(), corrected.id());
    }

    @Test
    void rejectsLatestCorrectionThatWouldMakeBalanceNegativeAtomically() {
        Account account = account();
        Movement latest = account.registerMovement(Money.of("-20"), NOW, ACTIVE_CUSTOMER);

        InsufficientBalanceException exception = assertThrows(InsufficientBalanceException.class,
                () -> account.correctLatestMovement(latest, Money.of("-101"), NOW.plusSeconds(1), true));

        assertEquals("Saldo no disponible", exception.getMessage());
        assertEquals(Money.of("80"), account.currentBalance());
        assertEquals(Money.of("-20"), latest.amount());
    }

    @Test
    void rejectsHistoricalMovementEdit() {
        Account account = account();
        Movement historical = account.registerMovement(Money.of("-20"), NOW, ACTIVE_CUSTOMER);
        account.registerMovement(Money.of("10"), NOW.plusSeconds(1), ACTIVE_CUSTOMER);

        assertThrows(MovementNotEditableException.class,
                () -> account.correctLatestMovement(historical, Money.of("-10"), NOW, false));
        assertEquals(Money.of("90"), account.currentBalance());
    }

    @Test
    void accountDetailsChangeThroughBehaviorMethods() {
        Account account = account();

        account.updateType(AccountType.CORRIENTE);
        account.changeStatus(false);

        assertEquals(AccountType.CORRIENTE, account.accountType());
        assertFalse(account.status());
        assertEquals(Money.of("100"), account.currentBalance());
    }

    @Test
    void customerReferenceRejectsDuplicateOrOlderUpdates() {
        CustomerRef current = new CustomerRef(7L, "Taylor Reed", true, 4L, "event-4", NOW);

        assertFalse(current.shouldApplyUpdate(4L, "event-4"));
        assertFalse(current.shouldApplyUpdate(3L, "event-old"));
        assertTrue(current.shouldApplyUpdate(5L, "event-5"));
    }

    private static Account account() {
        return Account.create(10L, new AccountNumber("478758"), AccountType.AHORROS,
                Money.of("100.00"), 7L, ACTIVE_CUSTOMER);
    }
}
