package com.banking.account.application.usecase;

import com.banking.account.application.port.out.CustomerRefRepositoryPort;
import com.banking.account.domain.model.CustomerRef;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SyncCustomerRefUseCaseTest {

    private static final Instant NOW = Instant.parse("2026-03-01T10:00:00Z");
    @Mock private CustomerRefRepositoryPort customerRefRepository;

    @Test
    void createsCustomerReferenceWhenItDoesNotExist() {
        when(customerRefRepository.findByCustomerId(7L)).thenReturn(Optional.empty());
        SyncCustomerRefUseCase useCase = new SyncCustomerRefUseCase(customerRefRepository);

        useCase.sync(7L, "Taylor Reed", true, 1L, "event-1", NOW);

        ArgumentCaptor<CustomerRef> captor = ArgumentCaptor.forClass(CustomerRef.class);
        verify(customerRefRepository).save(captor.capture());
        assertEquals(1L, captor.getValue().version());
        assertEquals("event-1", captor.getValue().lastEventId());
    }

    @Test
    void updatesExistingReferenceOnNewerVersion() {
        CustomerRef existing = new CustomerRef(7L, "Taylor Reed", true, 1L, "event-1", NOW);
        when(customerRefRepository.findByCustomerId(7L)).thenReturn(Optional.of(existing));
        SyncCustomerRefUseCase useCase = new SyncCustomerRefUseCase(customerRefRepository);

        useCase.sync(7L, "Taylor R.", false, 2L, "event-2", NOW.plusSeconds(1));

        ArgumentCaptor<CustomerRef> captor = ArgumentCaptor.forClass(CustomerRef.class);
        verify(customerRefRepository).save(captor.capture());
        assertEquals("Taylor R.", captor.getValue().name());
        assertEquals(false, captor.getValue().status());
        assertEquals(2L, captor.getValue().version());
    }

    @Test
    void ignoresDuplicateAndOlderEvents() {
        CustomerRef existing = new CustomerRef(7L, "Taylor Reed", true, 2L, "event-2", NOW);
        when(customerRefRepository.findByCustomerId(7L)).thenReturn(Optional.of(existing));
        SyncCustomerRefUseCase useCase = new SyncCustomerRefUseCase(customerRefRepository);

        useCase.sync(7L, "Stale name", false, 2L, "event-2", NOW.plusSeconds(1));
        useCase.sync(7L, "Older name", false, 1L, "event-1", NOW.plusSeconds(2));

        verify(customerRefRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }
}
