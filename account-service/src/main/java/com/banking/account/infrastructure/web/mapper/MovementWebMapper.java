package com.banking.account.infrastructure.web.mapper;

import com.banking.account.application.command.RegisterMovementCommand;
import com.banking.account.application.command.UpdateMovementCommand;
import com.banking.account.application.port.out.PageResult;
import com.banking.account.domain.model.Movement;
import com.banking.account.infrastructure.web.dto.MovementResponse;
import com.banking.account.infrastructure.web.dto.PageResponse;
import com.banking.account.infrastructure.web.dto.RegisterMovementRequest;
import com.banking.account.infrastructure.web.dto.UpdateMovementRequest;
import org.springframework.stereotype.Component;

@Component
public class MovementWebMapper {

    public RegisterMovementCommand toCommand(RegisterMovementRequest request, String idempotencyKey) {
        return new RegisterMovementCommand(request.accountNumber(), request.amount(), idempotencyKey);
    }

    public UpdateMovementCommand toCommand(Long movementId, UpdateMovementRequest request) {
        return new UpdateMovementCommand(movementId, request.amount());
    }

    public MovementResponse toResponse(Movement movement) {
        return new MovementResponse(
                movement.id(),
                movement.accountId(),
                movement.date(),
                movement.movementType(),
                movement.amount().amount(),
                movement.balance().amount());
    }

    public PageResponse<MovementResponse> toResponse(PageResult<Movement> page) {
        return new PageResponse<>(
                page.content().stream().map(this::toResponse).toList(),
                page.page(), page.size(), page.totalElements(), page.totalPages());
    }
}
