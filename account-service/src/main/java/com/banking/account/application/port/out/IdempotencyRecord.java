package com.banking.account.application.port.out;

public record IdempotencyRecord(Long movementId, String requestFingerprint) {
}
