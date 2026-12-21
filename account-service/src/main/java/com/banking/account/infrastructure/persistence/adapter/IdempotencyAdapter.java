package com.banking.account.infrastructure.persistence.adapter;

import com.banking.account.application.port.out.IdempotencyPort;
import com.banking.account.application.port.out.IdempotencyRecord;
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
    public Optional<IdempotencyRecord> findByKey(String idempotencyKey) {
        return repository.findById(idempotencyKey)
                .map(entity -> new IdempotencyRecord(
                        entity.getMovementId(), entity.getRequestFingerprint()));
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void save(
            String idempotencyKey, Long movementId, String requestFingerprint, Instant createdAt) {
        repository.save(new IdempotencyKeyEntity(
                idempotencyKey, movementId, requestFingerprint, createdAt));
    }
}
