package com.banking.account.infrastructure.messaging;

import com.banking.account.application.usecase.SyncCustomerRefUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.support.Acknowledgment;

import java.time.Instant;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class CustomerEventsConsumerTest {

    @Test
    void mapsEventToUseCaseAndAcknowledgesMessage() {
        SyncCustomerRefUseCase useCase = mock(SyncCustomerRefUseCase.class);
        Acknowledgment acknowledgment = mock(Acknowledgment.class);
        Instant occurredAt = Instant.parse("2026-03-01T10:15:30Z");
        CustomerIntegrationEvent event = new CustomerIntegrationEvent(
                "event-17", "CUSTOMER_UPDATED", 17L, "Taylor Reed", true, 4L, occurredAt);

        new CustomerEventsConsumer(useCase).consume(event, acknowledgment);

        verify(useCase).sync(17L, "Taylor Reed", true, 4L, "event-17", occurredAt);
        verify(acknowledgment).acknowledge();
    }
}
