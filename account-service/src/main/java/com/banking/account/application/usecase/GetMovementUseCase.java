package com.banking.account.application.usecase;

import com.banking.account.application.exception.MovementNotFoundException;
import com.banking.account.application.port.out.MovementRepositoryPort;
import com.banking.account.application.port.out.PageResult;
import com.banking.account.domain.model.Movement;

public final class GetMovementUseCase {

    private static final int MAX_PAGE_SIZE = 100;
    private final MovementRepositoryPort movementRepository;

    public GetMovementUseCase(MovementRepositoryPort movementRepository) {
        this.movementRepository = movementRepository;
    }

    public Movement getById(Long id) {
        return movementRepository.findById(id).orElseThrow(() -> new MovementNotFoundException(id));
    }

    public PageResult<Movement> list(int page, int size) {
        return movementRepository.findAll(Math.max(0, page), Math.min(MAX_PAGE_SIZE, Math.max(1, size)));
    }
}
