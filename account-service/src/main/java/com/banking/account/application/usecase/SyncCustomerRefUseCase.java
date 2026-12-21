package com.banking.account.application.usecase;

import com.banking.account.application.port.out.CustomerRefRepositoryPort;
import com.banking.account.domain.model.CustomerRef;

import java.time.Instant;

public class SyncCustomerRefUseCase {

    private final CustomerRefRepositoryPort customerRefRepository;

    public SyncCustomerRefUseCase(CustomerRefRepositoryPort customerRefRepository) {
        this.customerRefRepository = customerRefRepository;
    }

    public void sync(
            Long customerId,
            String name,
            boolean status,
            long version,
            String eventId,
            Instant occurredAt) {
        CustomerRef incoming = new CustomerRef(
                customerId, name, status, version, eventId, occurredAt);
        CustomerRef current = customerRefRepository.findByCustomerId(customerId).orElse(null);
        if (current == null || current.shouldApplyUpdate(version, eventId)) {
            customerRefRepository.save(incoming);
        }
    }
}
