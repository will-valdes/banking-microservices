package com.banking.customer.infrastructure.messaging;

import com.banking.customer.application.port.out.CustomerEventPublisherPort;
import com.banking.customer.domain.event.CustomerCreatedEvent;
import com.banking.customer.domain.event.CustomerDeactivatedEvent;
import com.banking.customer.domain.event.CustomerUpdatedEvent;
import com.banking.customer.domain.event.DomainEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

@Component
public class KafkaCustomerEventPublisher implements CustomerEventPublisherPort {

    private static final Logger LOGGER = LoggerFactory.getLogger(KafkaCustomerEventPublisher.class);

    private final KafkaTemplate<String, CustomerIntegrationEvent> kafkaTemplate;
    private final String topic;

    public KafkaCustomerEventPublisher(
            KafkaTemplate<String, CustomerIntegrationEvent> kafkaTemplate,
            @org.springframework.beans.factory.annotation.Value(
                    "${banking.kafka.topics.customer-events:customer.events}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    @Override
    public void publishAll(List<DomainEvent> events) {
        List<CustomerIntegrationEvent> integrationEvents = events.stream()
                .map(this::toIntegrationEvent)
                .toList();
        if (integrationEvents.isEmpty()) {
            return;
        }

        if (TransactionSynchronizationManager.isActualTransactionActive()
                && TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    integrationEvents.forEach(KafkaCustomerEventPublisher.this::send);
                }
            });
        } else {
            integrationEvents.forEach(this::send);
        }
    }

    private CustomerIntegrationEvent toIntegrationEvent(DomainEvent event) {
        if (event instanceof CustomerCreatedEvent created) {
            return new CustomerIntegrationEvent(created.eventId(), "CUSTOMER_CREATED",
                    created.customerId(), created.name(), created.status(),
                    created.version(), created.occurredAt());
        }
        if (event instanceof CustomerUpdatedEvent updated) {
            return new CustomerIntegrationEvent(updated.eventId(), "CUSTOMER_UPDATED",
                    updated.customerId(), updated.name(), updated.status(),
                    updated.version(), updated.occurredAt());
        }
        if (event instanceof CustomerDeactivatedEvent deactivated) {
            return new CustomerIntegrationEvent(deactivated.eventId(), "CUSTOMER_DEACTIVATED",
                    deactivated.customerId(), deactivated.name(), deactivated.status(),
                    deactivated.version(), deactivated.occurredAt());
        }
        throw new IllegalArgumentException("Unsupported customer domain event: " + event.getClass().getName());
    }

    private void send(CustomerIntegrationEvent event) {
        try {
            kafkaTemplate.send(topic, event.customerId().toString(), event)
                    .whenComplete((result, failure) -> {
                        if (failure != null) {
                            logFailure(event, failure);
                        }
                    });
        } catch (RuntimeException failure) {
            logFailure(event, failure);
            throw failure;
        }
    }

    private void logFailure(CustomerIntegrationEvent event, Throwable failure) {
        // A Transactional Outbox with a relay worker is the documented reliability upgrade.
        LOGGER.error("Failed to publish customer event eventId={} customerId={} version={}",
                event.eventId(), event.customerId(), event.version(), failure);
    }
}
