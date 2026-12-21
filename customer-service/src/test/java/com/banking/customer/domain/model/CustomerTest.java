package com.banking.customer.domain.model;

import com.banking.customer.domain.event.CustomerCreatedEvent;
import com.banking.customer.domain.event.CustomerDeactivatedEvent;
import com.banking.customer.domain.event.CustomerUpdatedEvent;
import com.banking.customer.domain.exception.InvalidCustomerException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomerTest {

    private static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");

    @Test
    void createsActiveCustomerAndRecordsCreatedEvent() {
        Customer customer = createCustomer();

        assertEquals(1L, customer.id());
        assertEquals("Alex Morgan", customer.name());
        assertEquals(Gender.OTHER, customer.gender());
        assertEquals(32, customer.age());
        assertEquals("ID-100", customer.identification());
        assertEquals("1 Main Street", customer.address());
        assertEquals("555-0100", customer.phone());
        assertEquals("hashed-password", customer.passwordHash());
        assertTrue(customer.status());
        assertEquals(1L, customer.version());

        CustomerCreatedEvent event = assertInstanceOf(
                CustomerCreatedEvent.class, customer.pullDomainEvents().get(0));
        assertEquals(1L, event.customerId());
        assertEquals("Alex Morgan", event.name());
        assertTrue(event.status());
        assertEquals(1L, event.version());
        assertEquals(NOW, event.occurredAt());
        assertNotNull(event.eventId());
    }

    @Test
    void rejectsNullOrBlankRequiredTextFields() {
        assertInvalidCustomer(() -> Customer.create(1L, null, Gender.F, 30, "ID-1",
                "Address", "Phone", "hash", NOW));
        assertInvalidCustomer(() -> Customer.create(1L, " ", Gender.F, 30, "ID-1",
                "Address", "Phone", "hash", NOW));
        assertInvalidCustomer(() -> Customer.create(1L, "Name", Gender.F, 30, null,
                "Address", "Phone", "hash", NOW));
        assertInvalidCustomer(() -> Customer.create(1L, "Name", Gender.F, 30, " ",
                "Address", "Phone", "hash", NOW));
        assertInvalidCustomer(() -> Customer.create(1L, "Name", Gender.F, 30, "ID-1",
                null, "Phone", "hash", NOW));
        assertInvalidCustomer(() -> Customer.create(1L, "Name", Gender.F, 30, "ID-1",
                " ", "Phone", "hash", NOW));
        assertInvalidCustomer(() -> Customer.create(1L, "Name", Gender.F, 30, "ID-1",
                "Address", null, "hash", NOW));
        assertInvalidCustomer(() -> Customer.create(1L, "Name", Gender.F, 30, "ID-1",
                "Address", " ", "hash", NOW));
        assertInvalidCustomer(() -> Customer.create(1L, "Name", Gender.F, 30, "ID-1",
                "Address", "Phone", null, NOW));
        assertInvalidCustomer(() -> Customer.create(1L, "Name", Gender.F, 30, "ID-1",
                "Address", "Phone", " ", NOW));
    }

    @Test
    void rejectsNegativeAgeAndMissingGender() {
        assertInvalidCustomer(() -> Customer.create(1L, "Name", Gender.F, -1, "ID-1",
                "Address", "Phone", "hash", NOW));
        assertInvalidCustomer(() -> Customer.create(1L, "Name", null, 30, "ID-1",
                "Address", "Phone", "hash", NOW));
        assertThrows(IllegalArgumentException.class, () -> Gender.valueOf("INVALID"));
    }

    @Test
    void deactivateChangesStatusVersionAndRecordsEvent() {
        Customer customer = createCustomer();
        customer.pullDomainEvents();

        customer.deactivate(NOW.plusSeconds(1));

        assertFalse(customer.status());
        assertEquals(2L, customer.version());
        CustomerDeactivatedEvent event = assertInstanceOf(
                CustomerDeactivatedEvent.class, customer.pullDomainEvents().get(0));
        assertEquals(1L, event.customerId());
        assertFalse(event.status());
        assertEquals(2L, event.version());
        assertEquals(NOW.plusSeconds(1), event.occurredAt());
    }

    @Test
    void deactivatingAlreadyInactiveCustomerIsIdempotent() {
        Customer customer = Customer.reconstitute(1L, "Alex Morgan", Gender.OTHER, 32, "ID-100",
                "1 Main Street", "555-0100", "hashed-password", false, 4L);

        customer.deactivate(NOW);

        assertFalse(customer.status());
        assertEquals(4L, customer.version());
        assertTrue(customer.pullDomainEvents().isEmpty());
    }

    @Test
    void updateContactInfoChangesOnlyContactFieldsAndRecordsEvent() {
        Customer customer = createCustomer();
        customer.pullDomainEvents();

        customer.updateContactInfo("2 New Street", "555-0199", NOW.plusSeconds(1));

        assertEquals("Alex Morgan", customer.name());
        assertEquals(Gender.OTHER, customer.gender());
        assertEquals(32, customer.age());
        assertEquals("ID-100", customer.identification());
        assertEquals("2 New Street", customer.address());
        assertEquals("555-0199", customer.phone());
        assertEquals("hashed-password", customer.passwordHash());
        assertEquals(2L, customer.version());
        assertInstanceOf(CustomerUpdatedEvent.class, customer.pullDomainEvents().get(0));
    }

    @Test
    void updateContactInfoRejectsBlankValuesWithoutPartialMutation() {
        Customer customer = createCustomer();
        customer.pullDomainEvents();

        assertInvalidCustomer(() -> customer.updateContactInfo("New Street", " ", NOW));
        assertInvalidCustomer(() -> customer.updateContactInfo(null, "555-0199", NOW));

        assertEquals("1 Main Street", customer.address());
        assertEquals("555-0100", customer.phone());
        assertEquals(1L, customer.version());
        assertTrue(customer.pullDomainEvents().isEmpty());
    }

    @Test
    void updateProfileAndPasswordHashAdvanceVersionAndRecordEvents() {
        Customer customer = createCustomer();
        customer.pullDomainEvents();

        customer.updateProfile("Alex M.", Gender.F, 33, "2 New Street", "555-0199",
                NOW.plusSeconds(1));
        customer.changePasswordHash("new-hash", NOW.plusSeconds(2));

        assertEquals("Alex M.", customer.name());
        assertEquals(Gender.F, customer.gender());
        assertEquals(33, customer.age());
        assertEquals("new-hash", customer.passwordHash());
        assertEquals(3L, customer.version());
        List<?> events = customer.pullDomainEvents();
        assertEquals(2, events.size());
        assertInstanceOf(CustomerUpdatedEvent.class, events.get(0));
        assertInstanceOf(CustomerUpdatedEvent.class, events.get(1));
    }

    @Test
    void reconstitutingCustomerDoesNotRegisterEventsAndPullClearsEvents() {
        Customer loaded = Customer.reconstitute(1L, "Alex Morgan", Gender.OTHER, 32, "ID-100",
                "1 Main Street", "555-0100", "hashed-password", true, 7L);
        assertTrue(loaded.pullDomainEvents().isEmpty());

        Customer created = createCustomer();
        assertEquals(1, created.pullDomainEvents().size());
        assertTrue(created.pullDomainEvents().isEmpty());
    }

    private static Customer createCustomer() {
        return Customer.create(1L, "Alex Morgan", Gender.OTHER, 32, "ID-100",
                "1 Main Street", "555-0100", "hashed-password", NOW);
    }

    private static void assertInvalidCustomer(Runnable action) {
        assertThrows(InvalidCustomerException.class, action::run);
    }
}
