package com.banking.account.infrastructure.persistence.adapter;

import com.banking.account.domain.model.Money;
import com.banking.account.domain.model.Movement;
import com.banking.account.domain.model.MovementType;
import com.banking.account.infrastructure.persistence.entity.MovementEntity;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MovementPersistenceMapperTest {

    private final MovementPersistenceMapper mapper = new MovementPersistenceMapper();

    @Test
    void mapsMovementToEntityAndBackThroughReconstitution() {
        Instant date = Instant.parse("2026-03-01T10:15:30Z");
        Movement movement = Movement.reconstitute(
                22L, 17L, date, MovementType.WITHDRAWAL, Money.of("-14.50"), Money.of("85.50"));

        MovementEntity entity = mapper.toEntity(movement);
        Movement restored = mapper.toDomain(entity);

        assertEquals(22L, restored.id());
        assertEquals(17L, restored.accountId());
        assertEquals(date, restored.date());
        assertEquals(MovementType.WITHDRAWAL, restored.movementType());
        assertEquals(Money.of("-14.50"), restored.amount());
        assertEquals(Money.of("85.50"), restored.balance());
    }
}
