package com.banking.account.infrastructure.persistence.repository;

import com.banking.account.infrastructure.persistence.entity.MovementEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface MovementJpaRepository extends JpaRepository<MovementEntity, Long> {

    Optional<MovementEntity> findTopByAccountIdOrderByDateDescIdDesc(Long accountId);

    List<MovementEntity> findByAccountIdAndDateGreaterThanEqualAndDateLessThanOrderByDateAscIdAsc(
            Long accountId, Instant startInclusive, Instant endExclusive);

    Page<MovementEntity> findAll(Pageable pageable);
}
