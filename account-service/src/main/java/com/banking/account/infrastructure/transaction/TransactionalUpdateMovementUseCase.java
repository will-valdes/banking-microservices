package com.banking.account.infrastructure.transaction;

import com.banking.account.application.command.UpdateMovementCommand;
import com.banking.account.application.port.out.AccountRepositoryPort;
import com.banking.account.application.port.out.MovementRepositoryPort;
import com.banking.account.application.usecase.UpdateMovementUseCase;
import com.banking.account.domain.model.Movement;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

public class TransactionalUpdateMovementUseCase extends UpdateMovementUseCase {

    public TransactionalUpdateMovementUseCase(
            AccountRepositoryPort accountRepository,
            MovementRepositoryPort movementRepository,
            Clock clock) {
        super(accountRepository, movementRepository, clock);
    }

    @Override
    @Transactional
    public Movement update(UpdateMovementCommand command) {
        return super.update(command);
    }
}
