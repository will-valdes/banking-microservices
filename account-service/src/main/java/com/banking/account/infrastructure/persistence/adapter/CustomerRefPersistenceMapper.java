package com.banking.account.infrastructure.persistence.adapter;

import com.banking.account.domain.model.CustomerRef;
import com.banking.account.infrastructure.persistence.entity.CustomerRefEntity;
import org.springframework.stereotype.Component;

@Component
public class CustomerRefPersistenceMapper {

    public CustomerRefEntity toEntity(CustomerRef customerRef) {
        return new CustomerRefEntity(
                customerRef.customerId(),
                customerRef.name(),
                customerRef.status(),
                customerRef.version(),
                customerRef.lastEventId(),
                customerRef.updatedAt());
    }

    public CustomerRef toDomain(CustomerRefEntity entity) {
        return new CustomerRef(
                entity.getCustomerId(),
                entity.getName(),
                entity.isStatus(),
                entity.getVersion(),
                entity.getLastEventId(),
                entity.getUpdatedAt());
    }
}
