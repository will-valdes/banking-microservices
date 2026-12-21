package com.banking.account.infrastructure.persistence.adapter;

import com.banking.account.application.port.out.IdempotencyPort;
import com.banking.account.infrastructure.persistence.entity.IdempotencyKeyEntity;
import com.banking.account.infrastructure.persistence.repository.IdempotencyKeyJpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Repository
public class IdempotencyAdapter implements IdempotencyPort {

    private final IdempotencyKeyJpaRepository repository;

    public IdempotencyAdapter(IdempotencyKeyJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<Long> findMovementIdByKey(String idempotencyKey) {
        return repository.findById(idempotencyKey).map(IdempotencyKeyEntity::getMovementId);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void save(String idempotencyKey, Long movementId, Instant createdAt) {
        repository.save(new IdempotencyKeyEntity(idempotencyKey, movementId, null, createdAt));
    }
}
