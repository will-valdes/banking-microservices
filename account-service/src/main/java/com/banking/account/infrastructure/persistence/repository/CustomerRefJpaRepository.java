package com.banking.account.infrastructure.persistence.repository;

import com.banking.account.infrastructure.persistence.entity.CustomerRefEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRefJpaRepository extends JpaRepository<CustomerRefEntity, Long> {
}
