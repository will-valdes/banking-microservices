package com.banking.account.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
class CustomerToAccountEventIntegrationTest extends PostgresIntegrationTestBase {

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void customerEventsAreAppliedIdempotentlyAndStaleVersionsAreIgnored() throws Exception {
        long customerId = 700_000_000L + Math.abs(UUID.randomUUID().getMostSignificantBits() % 100_000_000L);
        Instant occurredAt = Instant.now();
        String eventId = UUID.randomUUID().toString();
        String event = event(eventId, "CUSTOMER_CREATED", customerId, "Integration Customer", true, 2, occurredAt);

        kafkaTemplate.send("customer.events", Long.toString(customerId), event)
                .get(10, TimeUnit.SECONDS);
        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
            assertThat(customerName(customerId)).isEqualTo("Integration Customer");
            assertThat(customerVersion(customerId)).isEqualTo(2L);
        });

        kafkaTemplate.send("customer.events", Long.toString(customerId), event)
                .get(10, TimeUnit.SECONDS);
        String staleEvent = event(
                UUID.randomUUID().toString(), "CUSTOMER_UPDATED", customerId, "Stale Customer",
                true, 1, occurredAt.minusSeconds(30));
        kafkaTemplate.send("customer.events", Long.toString(customerId), staleEvent)
                .get(10, TimeUnit.SECONDS);

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            assertThat(customerName(customerId)).isEqualTo("Integration Customer");
            assertThat(customerVersion(customerId)).isEqualTo(2L);
            assertThat(jdbcTemplate.queryForObject(
                    "SELECT last_event_id FROM account_schema.customer_ref WHERE customer_id = ?",
                    String.class, customerId)).isEqualTo(eventId);
        });
    }

    private String event(
            String eventId,
            String eventType,
            long customerId,
            String name,
            boolean status,
            long version,
            Instant occurredAt) {
        return """
                {"eventId":"%s","eventType":"%s","customerId":%d,"name":"%s",
                 "status":%s,"version":%d,"occurredAt":"%s"}
                """.formatted(eventId, eventType, customerId, name, status, version, occurredAt);
    }

    private String customerName(long customerId) {
        return jdbcTemplate.query(
                "SELECT name FROM account_schema.customer_ref WHERE customer_id = ?",
                (resultSet, rowNumber) -> resultSet.getString(1), customerId)
                .stream()
                .findFirst()
                .orElse(null);
    }

    private Long customerVersion(long customerId) {
        return jdbcTemplate.query(
                "SELECT version FROM account_schema.customer_ref WHERE customer_id = ?",
                (resultSet, rowNumber) -> resultSet.getLong(1), customerId)
                .stream()
                .findFirst()
                .orElse(null);
    }
}
