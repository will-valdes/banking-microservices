package com.banking.account.infrastructure.persistence.adapter;

import com.banking.account.domain.model.Money;
import com.banking.account.domain.model.Movement;
import com.banking.account.infrastructure.persistence.entity.MovementEntity;
import org.springframework.stereotype.Component;

@Component
public class MovementPersistenceMapper {

    public MovementEntity toEntity(Movement movement) {
        return new MovementEntity(
                movement.id(),
                movement.date(),
                movement.movementType(),
                movement.amount().amount(),
                movement.balance().amount(),
                movement.accountId());
    }

    public Movement toDomain(MovementEntity entity) {
        return Movement.reconstitute(
                entity.getId(),
                entity.getAccountId(),
                entity.getDate(),
                entity.getMovementType(),
                Money.of(entity.getAmount()),
                Money.of(entity.getBalance()));
    }
}
