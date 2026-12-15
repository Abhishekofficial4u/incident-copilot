package dev.incidentcopilot.notify.consumer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.incidentcopilot.notify.notification.NotificationService;
import java.io.IOException;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Reads {@code orders.events}. Events this service does not care about are skipped.
 * A message that cannot be read, or fails after retries, goes to {@code orders.events.DLT}
 * (see {@link KafkaErrorHandlingConfig}).
 */
@Component
public class OrderEventsListener {

    private static final Logger log = LoggerFactory.getLogger(OrderEventsListener.class);

    private final ObjectMapper json;
    private final NotificationService notifications;

    /**
     * @param json          JSON mapper
     * @param notifications notification logic
     */
    public OrderEventsListener(ObjectMapper json, NotificationService notifications) {
        this.json = json;
        this.notifications = notifications;
    }

    /**
     * @param record one Kafka message: key is the order id, value is the event JSON
     * @throws IOException if the value is not valid JSON (sent to the dead-letter topic)
     */
    @KafkaListener(topics = "${orders.events-topic:orders.events}", groupId = "${spring.application.name}")
    public void onMessage(ConsumerRecord<String, String> record) throws IOException {
        JsonNode node = json.readTree(record.value());
        String type = node.path("eventType").asText();
        if (!"OrderConfirmed".equals(type)) {
            log.debug("Ignoring event type '{}' at {}-{}@{}", type, record.topic(), record.partition(),
                    record.offset());
            return;
        }
        OrderConfirmedEvent event = json.treeToValue(node, OrderConfirmedEvent.class);
        if (event.eventId() == null || event.orderId() == null || event.customerId() == null) {
            throw new IllegalArgumentException("OrderConfirmed event is missing eventId, orderId or customerId");
        }
        notifications.orderConfirmed(event);
    }
}
