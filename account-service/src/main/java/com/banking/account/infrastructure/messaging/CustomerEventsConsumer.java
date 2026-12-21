package com.banking.account.infrastructure.messaging;

import com.banking.account.application.usecase.SyncCustomerRefUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
public class CustomerEventsConsumer {

    private static final Logger LOGGER = LoggerFactory.getLogger(CustomerEventsConsumer.class);

    private final SyncCustomerRefUseCase syncCustomerRefUseCase;

    public CustomerEventsConsumer(SyncCustomerRefUseCase syncCustomerRefUseCase) {
        this.syncCustomerRefUseCase = syncCustomerRefUseCase;
    }

    // A container error handler with a dead-letter topic is the production extension for repeated failures.
    @KafkaListener(
            topics = "${banking.kafka.topics.customer-events:customer.events}",
            groupId = "${spring.kafka.consumer.group-id:account-service-group}")
    public void consume(CustomerIntegrationEvent event, Acknowledgment acknowledgment) {
        syncCustomerRefUseCase.sync(
                event.customerId(),
                event.name(),
                event.status(),
                event.version(),
                event.eventId(),
                event.occurredAt());
        LOGGER.info("Processed customer event eventId={} eventType={} customerId={} version={}",
                event.eventId(), event.eventType(), event.customerId(), event.version());
        acknowledgment.acknowledge();
    }
}
