package com.banking.customer.infrastructure.persistence.repository;

import com.banking.customer.infrastructure.persistence.entity.CustomerEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CustomerJpaRepository extends JpaRepository<CustomerEntity, Long> {

    boolean existsByIdentification(String identification);

    @Query(value = "SELECT nextval('customer_schema.person_id_seq')", nativeQuery = true)
    Long nextPersonId();
}
