package com.banking.account.infrastructure.config;

import com.banking.account.application.port.out.AccountIdGeneratorPort;
import com.banking.account.application.port.out.AccountRepositoryPort;
import com.banking.account.application.port.out.CustomerRefRepositoryPort;
import com.banking.account.application.port.out.IdempotencyPort;
import com.banking.account.application.port.out.MovementRepositoryPort;
import com.banking.account.application.usecase.CreateAccountUseCase;
import com.banking.account.application.usecase.GenerateReportUseCase;
import com.banking.account.application.usecase.GetAccountUseCase;
import com.banking.account.application.usecase.GetMovementUseCase;
import com.banking.account.application.usecase.RegisterMovementUseCase;
import com.banking.account.application.usecase.SyncCustomerRefUseCase;
import com.banking.account.application.usecase.UpdateAccountUseCase;
import com.banking.account.application.usecase.UpdateMovementUseCase;
import com.banking.account.infrastructure.transaction.TransactionalCreateAccountUseCase;
import com.banking.account.infrastructure.transaction.TransactionalRegisterMovementUseCase;
import com.banking.account.infrastructure.transaction.TransactionalSyncCustomerRefUseCase;
import com.banking.account.infrastructure.transaction.TransactionalUpdateAccountUseCase;
import com.banking.account.infrastructure.transaction.TransactionalUpdateMovementUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class AccountBeanConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public CreateAccountUseCase createAccountUseCase(
            AccountRepositoryPort accountRepository,
            CustomerRefRepositoryPort customerRefRepository,
            AccountIdGeneratorPort accountIdGenerator) {
        return new TransactionalCreateAccountUseCase(
                accountRepository, customerRefRepository, accountIdGenerator);
    }

    @Bean
    public GetAccountUseCase getAccountUseCase(AccountRepositoryPort accountRepository) {
        return new GetAccountUseCase(accountRepository);
    }

    @Bean
    public UpdateAccountUseCase updateAccountUseCase(AccountRepositoryPort accountRepository) {
        return new TransactionalUpdateAccountUseCase(accountRepository);
    }

    @Bean
    public RegisterMovementUseCase registerMovementUseCase(
            AccountRepositoryPort accountRepository,
            MovementRepositoryPort movementRepository,
            CustomerRefRepositoryPort customerRefRepository,
            IdempotencyPort idempotencyPort,
            Clock clock) {
        return new TransactionalRegisterMovementUseCase(
                accountRepository, movementRepository, customerRefRepository, idempotencyPort, clock);
    }

    @Bean
    public GetMovementUseCase getMovementUseCase(MovementRepositoryPort movementRepository) {
        return new GetMovementUseCase(movementRepository);
    }

    @Bean
    public UpdateMovementUseCase updateMovementUseCase(
            AccountRepositoryPort accountRepository,
            MovementRepositoryPort movementRepository,
            Clock clock) {
        return new TransactionalUpdateMovementUseCase(accountRepository, movementRepository, clock);
    }

    @Bean
    public GenerateReportUseCase generateReportUseCase(
            AccountRepositoryPort accountRepository,
            MovementRepositoryPort movementRepository,
            CustomerRefRepositoryPort customerRefRepository) {
        return new GenerateReportUseCase(accountRepository, movementRepository, customerRefRepository);
    }

    @Bean
    public SyncCustomerRefUseCase syncCustomerRefUseCase(CustomerRefRepositoryPort customerRefRepository) {
        return new TransactionalSyncCustomerRefUseCase(customerRefRepository);
    }
}
