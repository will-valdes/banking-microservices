package com.banking.customer.infrastructure.messaging;

import com.banking.customer.domain.event.CustomerCreatedEvent;
import com.banking.customer.domain.event.DomainEvent;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.ArgumentCaptor;

class KafkaCustomerEventPublisherTest {

    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, CustomerIntegrationEvent> kafkaTemplate =
            mock(KafkaTemplate.class);

    @Test
    void mapsCustomerCreatedEventAndSendsUsingCustomerIdAsKey() {
        Instant occurredAt = Instant.parse("2026-03-01T10:15:30Z");
        CustomerCreatedEvent event = new CustomerCreatedEvent(
                "event-123", 27L, "Morgan Lee", true, 1L, occurredAt);
        when(kafkaTemplate.send(eq("customer.events"), eq("27"),
                any(CustomerIntegrationEvent.class)))
                .thenReturn(CompletableFuture.completedFuture(successfulSendResult()));

        KafkaCustomerEventPublisher publisher = new KafkaCustomerEventPublisher(
                kafkaTemplate, "customer.events");

        publisher.publishAll(List.<DomainEvent>of(event));

        ArgumentCaptor<CustomerIntegrationEvent> eventCaptor =
                ArgumentCaptor.forClass(CustomerIntegrationEvent.class);
        verify(kafkaTemplate).send(eq("customer.events"), eq("27"), eventCaptor.capture());
        CustomerIntegrationEvent published = eventCaptor.getValue();
        assertEquals("event-123", published.eventId());
        assertEquals("CUSTOMER_CREATED", published.eventType());
        assertEquals(27L, published.customerId());
        assertEquals("Morgan Lee", published.name());
        assertEquals(true, published.status());
        assertEquals(1L, published.version());
        assertEquals(occurredAt, published.occurredAt());
    }

    @SuppressWarnings("unchecked")
    private static SendResult<String, CustomerIntegrationEvent> successfulSendResult() {
        return mock(SendResult.class);
    }
}
