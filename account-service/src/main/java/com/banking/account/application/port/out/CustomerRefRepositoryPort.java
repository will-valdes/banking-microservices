package com.banking.account.application.port.out;

import com.banking.account.domain.model.CustomerRef;

import java.util.Optional;

public interface CustomerRefRepositoryPort {

    Optional<CustomerRef> findByCustomerId(Long customerId);

    CustomerRef save(CustomerRef customerRef);
}
