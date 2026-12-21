package com.banking.account.infrastructure.persistence.adapter;

import com.banking.account.application.port.out.MovementRepositoryPort;
import com.banking.account.application.port.out.PageResult;
import com.banking.account.domain.model.DateRange;
import com.banking.account.domain.model.Movement;
import com.banking.account.infrastructure.persistence.entity.MovementEntity;
import com.banking.account.infrastructure.persistence.repository.MovementJpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

@Repository
public class MovementRepositoryAdapter implements MovementRepositoryPort {

    private final MovementJpaRepository repository;
    private final MovementPersistenceMapper mapper;

    public MovementRepositoryAdapter(MovementJpaRepository repository, MovementPersistenceMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public Movement save(Movement movement) {
        MovementEntity saved = repository.save(mapper.toEntity(movement));
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<Movement> findById(Long id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<Movement> findLatestByAccountId(Long accountId) {
        return repository.findTopByAccountIdOrderByDateDescIdDesc(accountId).map(mapper::toDomain);
    }

    @Override
    public PageResult<Movement> findAll(int page, int size) {
        Page<MovementEntity> result = repository.findAll(PageRequest.of(page, size));
        return new PageResult<>(
                result.getContent().stream().map(mapper::toDomain).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages());
    }

    @Override
    public List<Movement> findByAccountIdAndDateRange(Long accountId, DateRange dateRange) {
        var startInclusive = dateRange.startDate().atStartOfDay(ZoneOffset.UTC).toInstant();
        var endExclusive = dateRange.endDate().plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        return repository.findByAccountIdAndDateGreaterThanEqualAndDateLessThanOrderByDateAscIdAsc(
                        accountId, startInclusive, endExclusive)
                .stream()
                .map(mapper::toDomain)
                .toList();
    }
}
