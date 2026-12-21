package com.banking.customer.infrastructure.persistence.adapter;

import com.banking.customer.domain.model.Customer;
import com.banking.customer.domain.model.Gender;
import com.banking.customer.infrastructure.persistence.entity.CustomerEntity;
import com.banking.customer.infrastructure.persistence.entity.PersonEntity;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomerPersistenceMapperTest {

    private final CustomerPersistenceMapper mapper = new CustomerPersistenceMapper();

    @Test
    void mapsCustomerToEntityAndBackWithoutEmittingDomainEvents() {
        Customer original = Customer.reconstitute(8L, "Morgan Lee", Gender.OTHER, 28,
                "ID-8", "8 Cedar Lane", "555-0108", "bcrypt-hash", false, 6L);

        CustomerEntity entity = mapper.toEntity(original);
        Customer mapped = mapper.toDomain(entity);

        assertTrue(entity instanceof PersonEntity);
        assertEquals(8L, mapped.id());
        assertEquals("Morgan Lee", mapped.name());
        assertEquals(Gender.OTHER, mapped.gender());
        assertEquals(28, mapped.age());
        assertEquals("ID-8", mapped.identification());
        assertEquals("8 Cedar Lane", mapped.address());
        assertEquals("555-0108", mapped.phone());
        assertEquals("bcrypt-hash", mapped.passwordHash());
        assertEquals(false, mapped.status());
        assertEquals(6L, mapped.version());
        assertTrue(mapped.pullDomainEvents().isEmpty());
    }
}
