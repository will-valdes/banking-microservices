package com.banking.account.application.usecase;

import com.banking.account.application.command.RegisterMovementCommand;
import com.banking.account.application.exception.IdempotencyConflictException;
import com.banking.account.application.port.out.AccountRepositoryPort;
import com.banking.account.application.port.out.CustomerRefRepositoryPort;
import com.banking.account.application.port.out.IdempotencyPort;
import com.banking.account.application.port.out.IdempotencyRecord;
import com.banking.account.application.port.out.MovementRepositoryPort;
import com.banking.account.domain.exception.InactiveCustomerException;
import com.banking.account.domain.exception.InsufficientBalanceException;
import com.banking.account.domain.model.Account;
import com.banking.account.domain.model.AccountNumber;
import com.banking.account.domain.model.AccountType;
import com.banking.account.domain.model.CustomerRef;
import com.banking.account.domain.model.Money;
import com.banking.account.domain.model.Movement;
import com.banking.account.domain.model.MovementType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegisterMovementUseCaseTest {

    private static final Instant NOW = Instant.parse("2026-03-01T10:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    @Mock private AccountRepositoryPort accountRepository;
    @Mock private MovementRepositoryPort movementRepository;
    @Mock private CustomerRefRepositoryPort customerRefRepository;
    @Mock private IdempotencyPort idempotencyPort;

    @Test
    void registersDepositAndWithdrawal() {
        Account account = account();
        when(accountRepository.findByAccountNumberForUpdate(new AccountNumber("478758")))
                .thenReturn(Optional.of(account));
        when(accountRepository.save(account)).thenReturn(account);
        when(customerRefRepository.findByCustomerId(7L)).thenReturn(Optional.of(activeCustomer()));
        when(movementRepository.save(any(Movement.class))).thenAnswer(invocation -> {
            Movement movement = invocation.getArgument(0);
            return Movement.reconstitute(21L, movement.accountId(), movement.date(),
                    movement.movementType(), movement.amount(), movement.balance());
        });
        RegisterMovementUseCase useCase = useCase();

        Movement deposit = useCase.register(new RegisterMovementCommand(
                "478758", new BigDecimal("25"), null));
        Movement withdrawal = useCase.register(new RegisterMovementCommand(
                "478758", new BigDecimal("-10"), null));

        assertEquals(Money.of("25"), deposit.amount());
        assertEquals(Money.of("125"), deposit.balance());
        assertEquals(MovementType.WITHDRAWAL, withdrawal.movementType());
        assertEquals(Money.of("115"), withdrawal.balance());
        verify(accountRepository, times(2)).save(account);
    }

    @Test
    void insufficientFundsKeepsBalanceAndDoesNotSave() {
        Account account = account();
        when(accountRepository.findByAccountNumberForUpdate(new AccountNumber("478758")))
                .thenReturn(Optional.of(account));
        when(customerRefRepository.findByCustomerId(7L)).thenReturn(Optional.of(activeCustomer()));

        InsufficientBalanceException exception = assertThrows(InsufficientBalanceException.class,
                () -> useCase().register(new RegisterMovementCommand(
                        "478758", new BigDecimal("-101"), null)));

        assertEquals("Saldo no disponible", exception.getMessage());
        assertEquals(Money.of("100"), account.currentBalance());
        verify(accountRepository, never()).save(any());
        verify(movementRepository, never()).save(any());
    }

    @Test
    void idempotencyReplayReturnsExistingMovementWithoutLockingOrSaving() {
        Movement existing = Movement.reconstitute(11L, 10L, NOW, MovementType.DEPOSIT,
                Money.of("5"), Money.of("105"));
        when(idempotencyPort.findByKey("retry-key")).thenReturn(Optional.of(
                new IdempotencyRecord(11L, "478758|5")));
        when(movementRepository.findById(11L)).thenReturn(Optional.of(existing));

        Movement result = useCase().register(new RegisterMovementCommand(
                "478758", new BigDecimal("5"), "retry-key"));

        assertEquals(existing, result);
        verify(accountRepository, never()).findByAccountNumberForUpdate(any());
        verify(accountRepository, never()).save(any());
        verify(movementRepository, never()).save(any());
    }

    @Test
    void idempotencyKeyCannotBeReusedWithAnotherPayload() {
        when(idempotencyPort.findByKey("retry-key")).thenReturn(Optional.of(
                new IdempotencyRecord(11L, "478758|5")));

        assertThrows(IdempotencyConflictException.class,
                () -> useCase().register(new RegisterMovementCommand(
                        "478758", new BigDecimal("25"), "retry-key")));

        verify(accountRepository, never()).findByAccountNumberForUpdate(any());
        verify(accountRepository, never()).save(any());
        verify(movementRepository, never()).save(any());
    }

    @Test
    void inactiveCustomerRejectsMovementWithoutSaving() {
        Account account = account();
        when(accountRepository.findByAccountNumberForUpdate(new AccountNumber("478758")))
                .thenReturn(Optional.of(account));
        when(customerRefRepository.findByCustomerId(7L)).thenReturn(
                Optional.of(new CustomerRef(7L, "Taylor Reed", false, 2, "e2", NOW)));

        assertThrows(InactiveCustomerException.class,
                () -> useCase().register(new RegisterMovementCommand(
                        "478758", new BigDecimal("5"), null)));

        verify(accountRepository, never()).save(any());
        verify(movementRepository, never()).save(any());
    }

    @Test
    void savesIdempotencyKeyAfterMovementIsPersisted() {
        Account account = account();
        when(accountRepository.findByAccountNumberForUpdate(new AccountNumber("478758")))
                .thenReturn(Optional.of(account));
        when(accountRepository.save(account)).thenReturn(account);
        when(customerRefRepository.findByCustomerId(7L)).thenReturn(Optional.of(activeCustomer()));
        when(idempotencyPort.findByKey("new-key")).thenReturn(Optional.empty());
        when(movementRepository.save(any(Movement.class))).thenAnswer(invocation -> {
            Movement movement = invocation.getArgument(0);
            return Movement.reconstitute(21L, movement.accountId(), movement.date(),
                    movement.movementType(), movement.amount(), movement.balance());
        });

        useCase().register(new RegisterMovementCommand("478758", new BigDecimal("5"), "new-key"));

        verify(idempotencyPort).save("new-key", 21L, "478758|5", NOW);
    }

    @Test
    void rechecksIdempotencyAfterLockToPreventConcurrentDuplicateDebits() {
        Movement existing = Movement.reconstitute(21L, 10L, NOW, MovementType.DEPOSIT,
                Money.of("5"), Money.of("105"));
        when(idempotencyPort.findByKey("race-key"))
                .thenReturn(Optional.empty(), Optional.of(
                        new IdempotencyRecord(21L, "478758|5")));
        when(accountRepository.findByAccountNumberForUpdate(new AccountNumber("478758")))
                .thenReturn(Optional.of(account()));
        when(movementRepository.findById(21L)).thenReturn(Optional.of(existing));

        Movement result = useCase().register(new RegisterMovementCommand(
                "478758", new BigDecimal("5"), "race-key"));

        assertEquals(existing, result);
        verify(accountRepository, never()).save(any());
        verify(movementRepository, never()).save(any());
    }

    private RegisterMovementUseCase useCase() {
        return new RegisterMovementUseCase(
                accountRepository, movementRepository, customerRefRepository, idempotencyPort, CLOCK);
    }

    private static Account account() {
        return Account.create(10L, new AccountNumber("478758"), AccountType.AHORROS,
                Money.of("100"), 7L, activeCustomer());
    }

    private static CustomerRef activeCustomer() {
        return new CustomerRef(7L, "Taylor Reed", true, 1, "e1", NOW);
    }
}
