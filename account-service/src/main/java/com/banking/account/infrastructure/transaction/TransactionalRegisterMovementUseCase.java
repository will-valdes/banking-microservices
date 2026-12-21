package com.banking.account.infrastructure.transaction;

import com.banking.account.application.command.RegisterMovementCommand;
import com.banking.account.application.port.out.AccountRepositoryPort;
import com.banking.account.application.port.out.CustomerRefRepositoryPort;
import com.banking.account.application.port.out.IdempotencyPort;
import com.banking.account.application.port.out.MovementRepositoryPort;
import com.banking.account.application.usecase.RegisterMovementUseCase;
import com.banking.account.domain.model.Movement;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

public class TransactionalRegisterMovementUseCase extends RegisterMovementUseCase {

    public TransactionalRegisterMovementUseCase(
            AccountRepositoryPort accountRepository,
            MovementRepositoryPort movementRepository,
            CustomerRefRepositoryPort customerRefRepository,
            IdempotencyPort idempotencyPort,
            Clock clock) {
        super(accountRepository, movementRepository, customerRefRepository, idempotencyPort, clock);
    }

    @Override
    @Transactional
    public Movement register(RegisterMovementCommand command) {
        return super.register(command);
    }
}
