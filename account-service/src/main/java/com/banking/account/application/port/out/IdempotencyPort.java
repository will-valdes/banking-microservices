package com.banking.account.application.port.out;

import java.time.Instant;
import java.util.Optional;

public interface IdempotencyPort {

    Optional<IdempotencyRecord> findByKey(String idempotencyKey);

    void save(String idempotencyKey, Long movementId, String requestFingerprint, Instant createdAt);
}
