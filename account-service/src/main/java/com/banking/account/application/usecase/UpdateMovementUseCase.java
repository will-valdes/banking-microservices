package com.banking.account.application.usecase;

import com.banking.account.application.command.UpdateMovementCommand;
import com.banking.account.application.exception.AccountNotFoundException;
import com.banking.account.application.exception.MovementNotFoundException;
import com.banking.account.application.port.out.AccountRepositoryPort;
import com.banking.account.application.port.out.MovementRepositoryPort;
import com.banking.account.domain.model.Account;
import com.banking.account.domain.model.Money;
import com.banking.account.domain.model.Movement;

import java.time.Clock;
import java.util.Optional;

public class UpdateMovementUseCase {

    private final AccountRepositoryPort accountRepository;
    private final MovementRepositoryPort movementRepository;
    private final Clock clock;

    public UpdateMovementUseCase(
            AccountRepositoryPort accountRepository,
            MovementRepositoryPort movementRepository,
            Clock clock) {
        this.accountRepository = accountRepository;
        this.movementRepository = movementRepository;
        this.clock = clock;
    }

    public Movement update(UpdateMovementCommand command) {
        Movement movement = movementRepository.findById(command.movementId())
                .orElseThrow(() -> new MovementNotFoundException(command.movementId()));
        Account account = accountRepository.findByIdForUpdate(movement.accountId())
                .orElseThrow(() -> new AccountNotFoundException(movement.accountId()));
        Optional<Movement> latest = movementRepository.findLatestByAccountId(account.id());
        boolean isLatest = latest.map(item -> item.id().equals(movement.id())).orElse(false);
        Movement corrected = account.correctLatestMovement(
                movement, Money.of(command.amount()), clock.instant(), isLatest);
        Account savedAccount = accountRepository.save(account);
        Movement movementToSave = Movement.create(corrected.id(), savedAccount.id(), corrected.date(),
                corrected.movementType(), corrected.amount(), corrected.balance());
        return movementRepository.save(movementToSave);
    }
}
