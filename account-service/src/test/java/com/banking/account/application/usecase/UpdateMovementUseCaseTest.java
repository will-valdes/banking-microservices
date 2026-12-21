package com.banking.account.application.usecase;

import com.banking.account.application.command.UpdateMovementCommand;
import com.banking.account.application.exception.MovementNotFoundException;
import com.banking.account.application.port.out.AccountRepositoryPort;
import com.banking.account.application.port.out.MovementRepositoryPort;
import com.banking.account.domain.exception.MovementNotEditableException;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UpdateMovementUseCaseTest {

    private static final Instant NOW = Instant.parse("2026-03-01T10:00:00Z");
    @Mock private AccountRepositoryPort accountRepository;
    @Mock private MovementRepositoryPort movementRepository;

    @Test
    void updatesLatestMovementAndAccountBalance() {
        Account account = account();
        Movement latest = Movement.reconstitute(11L, 10L, NOW, MovementType.WITHDRAWAL,
                Money.of("-20"), Money.of("80"));
        when(movementRepository.findById(11L)).thenReturn(Optional.of(latest));
        when(accountRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(account));
        when(accountRepository.save(account)).thenReturn(account);
        when(movementRepository.findLatestByAccountId(10L)).thenReturn(Optional.of(latest));
        when(movementRepository.save(any(Movement.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Movement updated = useCase().update(new UpdateMovementCommand(11L, new BigDecimal("-15")));

        assertEquals(Money.of("85"), updated.balance());
        assertEquals(Money.of("-15"), updated.amount());
        assertEquals(Money.of("85"), account.currentBalance());
        verify(accountRepository).save(account);
    }

    @Test
    void rejectsHistoricalMovementWithoutSaving() {
        Account account = account();
        Movement historical = Movement.reconstitute(11L, 10L, NOW, MovementType.WITHDRAWAL,
                Money.of("-20"), Money.of("80"));
        Movement latest = Movement.reconstitute(12L, 10L, NOW.plusSeconds(1), MovementType.DEPOSIT,
                Money.of("10"), Money.of("90"));
        when(movementRepository.findById(11L)).thenReturn(Optional.of(historical));
        when(accountRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(account));
        when(movementRepository.findLatestByAccountId(10L)).thenReturn(Optional.of(latest));

        assertThrows(MovementNotEditableException.class,
                () -> useCase().update(new UpdateMovementCommand(11L, new BigDecimal("-10"))));

        verify(accountRepository, never()).save(any());
        verify(movementRepository, never()).save(any());
    }

    @Test
    void missingMovementThrowsNotFound() {
        when(movementRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(MovementNotFoundException.class,
                () -> useCase().update(new UpdateMovementCommand(99L, BigDecimal.TEN)));
    }

    private UpdateMovementUseCase useCase() {
        return new UpdateMovementUseCase(accountRepository, movementRepository,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static Account account() {
        return Account.reconstitute(10L, new AccountNumber("478758"), AccountType.AHORROS,
                Money.of("100"), Money.of("80"), true, 7L);
    }
}
