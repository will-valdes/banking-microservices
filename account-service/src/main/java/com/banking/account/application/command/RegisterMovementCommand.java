package com.banking.account.application.command;

import java.math.BigDecimal;

public record RegisterMovementCommand(String accountNumber, BigDecimal amount, String idempotencyKey) {
}
