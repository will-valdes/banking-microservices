package com.banking.account.application.port.out;

import com.banking.account.domain.model.DateRange;
import com.banking.account.domain.model.Movement;

import java.util.List;
import java.util.Optional;

public interface MovementRepositoryPort {

    Movement save(Movement movement);

    Optional<Movement> findById(Long id);

    Optional<Movement> findLatestByAccountId(Long accountId);

    PageResult<Movement> findAll(int page, int size);

    List<Movement> findByAccountIdAndDateRange(Long accountId, DateRange dateRange);
}
