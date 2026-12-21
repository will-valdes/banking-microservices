package com.banking.account.application.usecase;

import com.banking.account.application.command.RegisterMovementCommand;
import com.banking.account.application.exception.AccountNotFoundException;
import com.banking.account.application.exception.CustomerRefNotFoundException;
import com.banking.account.application.exception.IdempotencyConflictException;
import com.banking.account.application.exception.MovementNotFoundException;
import com.banking.account.application.port.out.AccountRepositoryPort;
import com.banking.account.application.port.out.CustomerRefRepositoryPort;
import com.banking.account.application.port.out.IdempotencyPort;
import com.banking.account.application.port.out.IdempotencyRecord;
import com.banking.account.application.port.out.MovementRepositoryPort;
import com.banking.account.domain.model.Account;
import com.banking.account.domain.model.AccountNumber;
import com.banking.account.domain.model.CustomerRef;
import com.banking.account.domain.model.Money;
import com.banking.account.domain.model.Movement;

import java.time.Clock;
import java.util.Optional;

public class RegisterMovementUseCase {

    private final AccountRepositoryPort accountRepository;
    private final MovementRepositoryPort movementRepository;
    private final CustomerRefRepositoryPort customerRefRepository;
    private final IdempotencyPort idempotencyPort;
    private final Clock clock;

    public RegisterMovementUseCase(
            AccountRepositoryPort accountRepository,
            MovementRepositoryPort movementRepository,
            CustomerRefRepositoryPort customerRefRepository,
            IdempotencyPort idempotencyPort,
            Clock clock) {
        this.accountRepository = accountRepository;
        this.movementRepository = movementRepository;
        this.customerRefRepository = customerRefRepository;
        this.idempotencyPort = idempotencyPort;
        this.clock = clock;
    }

    public Movement register(RegisterMovementCommand command) {
        String idempotencyKey = normalizedIdempotencyKey(command.idempotencyKey());
        String requestFingerprint = requestFingerprint(command);
        Optional<Movement> existingMovement = findIdempotentMovement(
                idempotencyKey, requestFingerprint);
        if (existingMovement.isPresent()) {
            return existingMovement.get();
        }

        AccountNumber accountNumber = new AccountNumber(command.accountNumber());
        Account account = accountRepository.findByAccountNumberForUpdate(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException(accountNumber.value()));
        existingMovement = findIdempotentMovement(idempotencyKey, requestFingerprint);
        if (existingMovement.isPresent()) {
            return existingMovement.get();
        }
        CustomerRef customerRef = customerRefRepository.findByCustomerId(account.customerId())
                .orElseThrow(() -> new CustomerRefNotFoundException(account.customerId()));
        Movement movement = account.registerMovement(Money.of(command.amount()), clock.instant(), customerRef);
        Account savedAccount = accountRepository.save(account);
        Movement savedMovement = movementRepository.save(Movement.create(
                movement.id(), savedAccount.id(), movement.date(), movement.movementType(),
                movement.amount(), movement.balance()));
        if (idempotencyKey != null) {
            idempotencyPort.save(
                    idempotencyKey, savedMovement.id(), requestFingerprint, clock.instant());
        }
        return savedMovement;
    }

    private Optional<Movement> findIdempotentMovement(
            String idempotencyKey, String requestFingerprint) {
        if (idempotencyKey == null) {
            return Optional.empty();
        }
        Optional<IdempotencyRecord> existingRecord = idempotencyPort.findByKey(idempotencyKey);
        if (existingRecord.isEmpty()) {
            return Optional.empty();
        }
        IdempotencyRecord idempotencyRecord = existingRecord.get();
        if (!requestFingerprint.equals(idempotencyRecord.requestFingerprint())) {
            throw new IdempotencyConflictException(idempotencyKey);
        }
        Optional<Movement> movement = movementRepository.findById(idempotencyRecord.movementId());
        if (movement.isEmpty()) {
            throw new MovementNotFoundException(idempotencyRecord.movementId());
        }
        return movement;
    }

    private static String requestFingerprint(RegisterMovementCommand command) {
        if (command.idempotencyKey() == null || command.idempotencyKey().isBlank()) {
            return null;
        }
        return command.accountNumber().trim() + "|" + command.amount().stripTrailingZeros().toPlainString();
    }

    private static String normalizedIdempotencyKey(String key) {
        return key == null || key.isBlank() ? null : key.trim();
    }
}
