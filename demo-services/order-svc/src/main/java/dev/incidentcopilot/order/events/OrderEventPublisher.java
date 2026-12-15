package dev.incidentcopilot.order.events;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.incidentcopilot.order.order.Order;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Publishes order events to Kafka, keyed by order id so all events for one order stay in order
 * on one partition.
 *
 * <p>Publishing happens after the order is saved and is not part of the same transaction.
 * If Kafka is down the order still succeeds and the failure is logged; the event is lost.
 * A transactional outbox would close that gap (see ADR-009).
 */
@Component
public class OrderEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(OrderEventPublisher.class);

    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper json;
    private final String topic;
    private final String currency;

    /**
     * @param kafka    Kafka producer
     * @param json     JSON mapper
     * @param topic    topic name ({@code orders.events-topic})
     * @param currency shop currency ({@code payment.client.currency})
     */
    public OrderEventPublisher(KafkaTemplate<String, String> kafka, ObjectMapper json,
            @Value("${orders.events-topic:orders.events}") String topic,
            @Value("${payment.client.currency:USD}") String currency) {
        this.kafka = kafka;
        this.json = json;
        this.topic = topic;
        this.currency = currency;
    }

    /** @param order a confirmed order */
    public void orderConfirmed(Order order) {
        var event = new OrderConfirmedEvent(UUID.randomUUID(), OrderConfirmedEvent.TYPE, 1, Instant.now(),
                order.getId(), order.getCustomerId(), order.getTotalCents(), currency,
                order.getLines().stream().map(l -> new OrderConfirmedEvent.Line(l.getSku(), l.getQuantity())).toList());
        String payload;
        try {
            payload = json.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            log.error("Could not serialize OrderConfirmed for order {}", order.getId(), e);
            return;
        }
        try {
            kafka.send(topic, order.getId().toString(), payload).whenComplete((result, error) -> {
                if (error != null) {
                    log.error("Failed to publish OrderConfirmed for order {}: {}", order.getId(), error.toString());
                } else {
                    log.info("Published OrderConfirmed for order {} to {}-{}@{}", order.getId(), topic,
                            result.getRecordMetadata().partition(), result.getRecordMetadata().offset());
                }
            });
        } catch (RuntimeException e) {
            // send() itself throws when the broker cannot be reached within max.block.ms.
            log.error("Failed to publish OrderConfirmed for order {}: {}", order.getId(), e.toString());
        }
    }
}
