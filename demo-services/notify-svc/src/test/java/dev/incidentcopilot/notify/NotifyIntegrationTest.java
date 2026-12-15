package dev.incidentcopilot.notify;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import dev.incidentcopilot.notify.notification.NotificationRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.kafka.core.KafkaTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.redpanda.RedpandaContainer;

/**
 * Real Kafka (Redpanda) and Postgres: an event becomes exactly one notification even when
 * delivered twice, and a broken message lands on the dead-letter topic. Skipped without Docker.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
class NotifyIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    @ServiceConnection
    static RedpandaContainer kafka = new RedpandaContainer("docker.redpanda.com/redpandadata/redpanda:v24.2.7");

    @Autowired KafkaTemplate<String, String> producer;
    @Autowired NotificationRepository notifications;

    @Test
    void duplicateDeliveryProducesOneNotification() {
        UUID eventId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        String event = """
                {"eventId":"%s","eventType":"OrderConfirmed","schemaVersion":1,"occurredAt":"%s",
                 "orderId":"%s","customerId":"it-cust","totalCents":2999,"currency":"USD",
                 "lines":[{"sku":"SKU-MOUSE","quantity":1}],"someFutureField":true}"""
                .formatted(eventId, Instant.now(), orderId);

        producer.send("orders.events", orderId.toString(), event);
        producer.send("orders.events", orderId.toString(), event);

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() ->
                assertThat(notifications.findByCustomerIdOrderBySentAtDesc("it-cust")).hasSize(1));
        // Give the duplicate time to be processed, then check it was ignored.
        await().during(Duration.ofSeconds(2)).atMost(Duration.ofSeconds(5)).untilAsserted(() ->
                assertThat(notifications.findByCustomerIdOrderBySentAtDesc("it-cust")).hasSize(1));
    }

    @Test
    void unreadableMessageGoesToDeadLetterTopic() {
        producer.send("orders.events", "bad", "this is not json");

        try (var consumer = new KafkaConsumer<String, String>(Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "dlt-check",
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest"),
                new StringDeserializer(), new StringDeserializer())) {
            consumer.subscribe(List.of("orders.events.DLT"));
            // Poll on this thread (KafkaConsumer is single-threaded) until the message shows up.
            long deadline = System.nanoTime() + Duration.ofSeconds(30).toNanos();
            List<String> seen = new ArrayList<>();
            while (System.nanoTime() < deadline && !seen.contains("this is not json")) {
                consumer.poll(Duration.ofMillis(500)).forEach(r -> seen.add(r.value()));
            }
            assertThat(seen).contains("this is not json");
        }
    }
}
