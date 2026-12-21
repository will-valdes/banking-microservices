package com.banking.customer.application.usecase;

import com.banking.customer.application.command.CreateCustomerCommand;
import com.banking.customer.application.command.PatchCustomerCommand;
import com.banking.customer.application.command.UpdateCustomerCommand;
import com.banking.customer.application.exception.CustomerNotFoundException;
import com.banking.customer.application.exception.DuplicateIdentificationException;
import com.banking.customer.application.port.out.CustomerEventPublisherPort;
import com.banking.customer.application.port.out.CustomerIdGeneratorPort;
import com.banking.customer.application.port.out.CustomerRepositoryPort;
import com.banking.customer.application.port.out.PageResult;
import com.banking.customer.application.port.out.PasswordHasherPort;
import com.banking.customer.domain.event.CustomerCreatedEvent;
import com.banking.customer.domain.event.CustomerDeactivatedEvent;
import com.banking.customer.domain.event.CustomerUpdatedEvent;
import com.banking.customer.domain.event.DomainEvent;
import com.banking.customer.domain.model.Customer;
import com.banking.customer.domain.model.Gender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerApplicationUseCaseTest {

    private static final Instant NOW = Instant.parse("2026-02-01T12:30:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    @Mock
    private CustomerRepositoryPort customerRepository;

    @Mock
    private CustomerEventPublisherPort eventPublisher;

    @Mock
    private PasswordHasherPort passwordHasher;

    @Mock
    private CustomerIdGeneratorPort customerIdGenerator;

    private Customer customer;

    @BeforeEach
    void setUp() {
        customer = Customer.reconstitute(42L, "Taylor Reed", Gender.F, 30, "ID-42",
                "10 Oak Road", "555-0142", "old-hash", true, 1L);
    }

    @Test
    void createHashesPasswordSavesCustomerAndPublishesCreatedEvent() {
        CreateCustomerUseCase useCase = new CreateCustomerUseCase(
                customerRepository, eventPublisher, passwordHasher, customerIdGenerator, CLOCK);
        CreateCustomerCommand command = new CreateCustomerCommand("Taylor Reed", Gender.F, 30,
                "ID-42", "10 Oak Road", "555-0142", "plain-password");
        when(customerRepository.existsByIdentification("ID-42")).thenReturn(false);
        when(customerIdGenerator.nextId()).thenReturn(42L);
        when(passwordHasher.hash("plain-password")).thenReturn("hashed-password");
        when(customerRepository.save(any(Customer.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Customer created = useCase.create(command);

        assertEquals(42L, created.id());
        assertEquals("hashed-password", created.passwordHash());
        assertTrue(created.status());
        assertEquals(1L, created.version());
        ArgumentCaptor<Customer> customerCaptor = ArgumentCaptor.forClass(Customer.class);
        verify(customerRepository).save(customerCaptor.capture());
        ArgumentCaptor<List<DomainEvent>> eventsCaptor = eventListCaptor();
        verify(eventPublisher).publishAll(eventsCaptor.capture());
        assertInstanceOf(CustomerCreatedEvent.class, eventsCaptor.getValue().get(0));
        CustomerCreatedEvent event = (CustomerCreatedEvent) eventsCaptor.getValue().get(0);
        assertEquals(42L, event.customerId());
        assertEquals(NOW, event.occurredAt());
        assertEquals("hashed-password", customerCaptor.getValue().passwordHash());
    }

    @Test
    void createRejectsDuplicateIdentificationWithoutHashingSavingOrPublishing() {
        CreateCustomerUseCase useCase = new CreateCustomerUseCase(
                customerRepository, eventPublisher, passwordHasher, customerIdGenerator, CLOCK);
        when(customerRepository.existsByIdentification("ID-42")).thenReturn(true);

        assertThrows(DuplicateIdentificationException.class, () -> useCase.create(
                new CreateCustomerCommand("Taylor Reed", Gender.F, 30, "ID-42",
                        "10 Oak Road", "555-0142", "plain-password")));

        verify(passwordHasher, never()).hash(any());
        verify(customerIdGenerator, never()).nextId();
        verify(customerRepository, never()).save(any());
        verify(eventPublisher, never()).publishAll(any());
    }

    @Test
    void getByIdThrowsWhenCustomerDoesNotExist() {
        GetCustomerUseCase useCase = new GetCustomerUseCase(customerRepository);
        when(customerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(CustomerNotFoundException.class, () -> useCase.getById(99L));
    }

    @Test
    void listClampsPageAndSizeToSafeBounds() {
        GetCustomerUseCase useCase = new GetCustomerUseCase(customerRepository);
        when(customerRepository.findAll(0, 1)).thenReturn(new PageResult<>(List.of(), 0, 1, 0, 0));
        when(customerRepository.findAll(3, 100)).thenReturn(new PageResult<>(List.of(), 3, 100, 0, 0));

        assertEquals(0, useCase.list(-5, 0).page());
        assertEquals(1, useCase.list(-5, 0).size());
        assertEquals(3, useCase.list(3, 500).page());
        assertEquals(100, useCase.list(3, 500).size());
    }

    @Test
    void updateSavesAndPublishesUpdatedEvent() {
        UpdateCustomerUseCase useCase = new UpdateCustomerUseCase(customerRepository, eventPublisher, CLOCK);
        when(customerRepository.findById(42L)).thenReturn(Optional.of(customer));
        when(customerRepository.save(customer)).thenReturn(customer);

        Customer updated = useCase.update(new UpdateCustomerCommand(
                42L, "Taylor R.", Gender.OTHER, 31, "11 Oak Road", "555-0199"));

        assertEquals("Taylor R.", updated.name());
        assertEquals(Gender.OTHER, updated.gender());
        assertEquals(31, updated.age());
        assertEquals(2L, updated.version());
        ArgumentCaptor<List<DomainEvent>> eventsCaptor = eventListCaptor();
        verify(eventPublisher).publishAll(eventsCaptor.capture());
        assertInstanceOf(CustomerUpdatedEvent.class, eventsCaptor.getValue().get(0));
    }

    @Test
    void patchSavesAndPublishesUpdatedEvent() {
        UpdateCustomerUseCase useCase = new UpdateCustomerUseCase(customerRepository, eventPublisher, CLOCK);
        when(customerRepository.findById(42L)).thenReturn(Optional.of(customer));
        when(customerRepository.save(customer)).thenReturn(customer);

        Customer updated = useCase.patch(new PatchCustomerCommand(42L, "12 Oak Road", null));

        assertEquals("12 Oak Road", updated.address());
        assertEquals("555-0142", updated.phone());
        ArgumentCaptor<List<DomainEvent>> eventsCaptor = eventListCaptor();
        verify(eventPublisher).publishAll(eventsCaptor.capture());
        assertInstanceOf(CustomerUpdatedEvent.class, eventsCaptor.getValue().get(0));
    }

    @Test
    void updateAndPatchThrowWhenCustomerDoesNotExist() {
        UpdateCustomerUseCase useCase = new UpdateCustomerUseCase(customerRepository, eventPublisher, CLOCK);
        when(customerRepository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(CustomerNotFoundException.class, () -> useCase.update(
                new UpdateCustomerCommand(42L, "Taylor R.", Gender.F, 31, "Address", "Phone")));
        assertThrows(CustomerNotFoundException.class, () -> useCase.patch(
                new PatchCustomerCommand(42L, "Address", null)));
        verify(customerRepository, never()).save(any());
        verify(eventPublisher, never()).publishAll(any());
    }

    @Test
    void deactivateSavesAndPublishesDeactivatedEvent() {
        DeactivateCustomerUseCase useCase = new DeactivateCustomerUseCase(
                customerRepository, eventPublisher, CLOCK);
        when(customerRepository.findById(42L)).thenReturn(Optional.of(customer));
        when(customerRepository.save(customer)).thenReturn(customer);

        Customer deactivated = useCase.deactivate(42L);

        assertFalse(deactivated.status());
        assertEquals(2L, deactivated.version());
        ArgumentCaptor<List<DomainEvent>> eventsCaptor = eventListCaptor();
        verify(eventPublisher).publishAll(eventsCaptor.capture());
        assertInstanceOf(CustomerDeactivatedEvent.class, eventsCaptor.getValue().get(0));
    }

    @Test
    void deactivateAlreadyInactiveCustomerDoesNotSaveOrPublish() {
        Customer inactive = Customer.reconstitute(42L, "Taylor Reed", Gender.F, 30, "ID-42",
                "10 Oak Road", "555-0142", "old-hash", false, 2L);
        DeactivateCustomerUseCase useCase = new DeactivateCustomerUseCase(
                customerRepository, eventPublisher, CLOCK);
        when(customerRepository.findById(42L)).thenReturn(Optional.of(inactive));

        Customer result = useCase.deactivate(42L);

        assertFalse(result.status());
        verify(customerRepository, never()).save(any());
        verify(eventPublisher, never()).publishAll(any());
    }

    @Test
    void deactivateThrowsWhenCustomerDoesNotExist() {
        DeactivateCustomerUseCase useCase = new DeactivateCustomerUseCase(
                customerRepository, eventPublisher, CLOCK);
        when(customerRepository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(CustomerNotFoundException.class, () -> useCase.deactivate(42L));
    }

    @SuppressWarnings("unchecked")
    private static ArgumentCaptor<List<DomainEvent>> eventListCaptor() {
        return (ArgumentCaptor<List<DomainEvent>>) (ArgumentCaptor<?>) ArgumentCaptor.forClass(List.class);
    }
}
