package com.banking.account.application.command;

import java.math.BigDecimal;

public record UpdateMovementCommand(Long movementId, BigDecimal amount) {
}
