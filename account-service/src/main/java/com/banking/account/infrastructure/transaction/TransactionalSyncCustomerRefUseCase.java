package com.banking.account.infrastructure.transaction;

import com.banking.account.application.port.out.CustomerRefRepositoryPort;
import com.banking.account.application.usecase.SyncCustomerRefUseCase;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

public class TransactionalSyncCustomerRefUseCase extends SyncCustomerRefUseCase {

    public TransactionalSyncCustomerRefUseCase(CustomerRefRepositoryPort customerRefRepository) {
        super(customerRefRepository);
    }

    @Override
    @Transactional
    public void sync(
            Long customerId,
            String name,
            boolean status,
            long version,
            String eventId,
            Instant occurredAt) {
        super.sync(customerId, name, status, version, eventId, occurredAt);
    }
}
