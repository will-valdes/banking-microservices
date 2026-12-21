package com.banking.customer.domain.model;

import com.banking.customer.domain.event.CustomerCreatedEvent;
import com.banking.customer.domain.event.CustomerDeactivatedEvent;
import com.banking.customer.domain.event.CustomerUpdatedEvent;
import com.banking.customer.domain.event.DomainEvent;
import com.banking.customer.domain.exception.InvalidCustomerException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class Customer extends Person {

    private String passwordHash;
    private boolean status;
    private long version;
    private final transient List<DomainEvent> domainEvents = new ArrayList<>();

    private Customer(
            Long id,
            String name,
            Gender gender,
            int age,
            String identification,
            String address,
            String phone,
            String passwordHash,
            boolean status,
            long version) {
        super(id, name, gender, age, identification, address, phone);
        this.passwordHash = requireNonBlank(passwordHash, "passwordHash");
        if (version < 1) {
            throw new InvalidCustomerException("version must be positive");
        }
        this.status = status;
        this.version = version;
    }

    public static Customer create(
            Long id,
            String name,
            Gender gender,
            int age,
            String identification,
            String address,
            String phone,
            String passwordHash,
            Instant occurredAt) {
        Instant eventTime = requireOccurredAt(occurredAt);
        Customer customer = new Customer(id, name, gender, age, identification, address, phone,
                passwordHash, true, 1L);
        customer.domainEvents.add(new CustomerCreatedEvent(
                UUID.randomUUID().toString(), customer.id(), customer.name(), customer.status,
                customer.version, eventTime));
        return customer;
    }

    public static Customer reconstitute(
            Long id,
            String name,
            Gender gender,
            int age,
            String identification,
            String address,
            String phone,
            String passwordHash,
            boolean status,
            long version) {
        return new Customer(id, name, gender, age, identification, address, phone,
                passwordHash, status, version);
    }

    public String passwordHash() {
        return passwordHash;
    }

    public boolean status() {
        return status;
    }

    public long version() {
        return version;
    }

    public void deactivate(Instant occurredAt) {
        Instant eventTime = requireOccurredAt(occurredAt);
        if (!status) {
            return;
        }
        long nextVersion = nextVersion();
        status = false;
        version = nextVersion;
        domainEvents.add(new CustomerDeactivatedEvent(
                UUID.randomUUID().toString(), id(), name(), status, version, eventTime));
    }

    public void updateProfile(
            String name,
            Gender gender,
            int age,
            String address,
            String phone,
            Instant occurredAt) {
        Instant eventTime = requireOccurredAt(occurredAt);
        requireNonBlank(address, "address");
        requireNonBlank(phone, "phone");
        long nextVersion = nextVersion();
        updatePersonalInfo(name, gender, age);
        updateContactInfo(address, phone);
        version = nextVersion;
        recordUpdatedEvent(eventTime);
    }

    public void updateContactInfo(String address, String phone, Instant occurredAt) {
        Instant eventTime = requireOccurredAt(occurredAt);
        requireNonBlank(address, "address");
        requireNonBlank(phone, "phone");
        long nextVersion = nextVersion();
        super.updateContactInfo(address, phone);
        version = nextVersion;
        recordUpdatedEvent(eventTime);
    }

    public void changePasswordHash(String newPasswordHash, Instant occurredAt) {
        Instant eventTime = requireOccurredAt(occurredAt);
        String validatedPasswordHash = requireNonBlank(newPasswordHash, "passwordHash");
        long nextVersion = nextVersion();
        passwordHash = validatedPasswordHash;
        version = nextVersion;
        recordUpdatedEvent(eventTime);
    }

    public List<DomainEvent> pullDomainEvents() {
        List<DomainEvent> events = List.copyOf(domainEvents);
        domainEvents.clear();
        return events;
    }

    private void recordUpdatedEvent(Instant occurredAt) {
        domainEvents.add(new CustomerUpdatedEvent(
                UUID.randomUUID().toString(), id(), name(), status, version, occurredAt));
    }

    private long nextVersion() {
        try {
            return Math.incrementExact(version);
        } catch (ArithmeticException exception) {
            throw new InvalidCustomerException("version cannot be incremented");
        }
    }

    private static Instant requireOccurredAt(Instant occurredAt) {
        if (occurredAt == null) {
            throw new InvalidCustomerException("occurredAt must not be null");
        }
        return occurredAt;
    }
}
