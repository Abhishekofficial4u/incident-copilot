package dev.incidentcopilot.notify.notification;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

/**
 * A message sent to a customer. The id of the event that caused it is unique, so a
 * redelivered Kafka event never sends the same notification twice.
 */
@Entity
@Table(name = "notification")
public class Notification {

    @Id
    private UUID id;

    @Column(name = "event_id", nullable = false, unique = true)
    private UUID eventId;

    @Column(name = "customer_id", nullable = false, length = 64)
    private String customerId;

    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    @Column(nullable = false, length = 16)
    private String channel;

    @Column(nullable = false, length = 200)
    private String subject;

    @Column(nullable = false, length = 2000)
    private String body;

    @Column(name = "sent_at", nullable = false)
    private Instant sentAt;

    /** Optimistic-lock version; null until first saved, which tells Spring Data it is new. */
    @Version
    private Long version;

    /** For JPA only. */
    protected Notification() {
    }

    /**
     * @param eventId    event that caused this notification
     * @param customerId recipient
     * @param orderId    order it is about
     * @param channel    delivery channel, for example EMAIL
     * @param subject    subject line
     * @param body       message text
     */
    public Notification(UUID eventId, String customerId, UUID orderId, String channel, String subject,
            String body) {
        this.id = UUID.randomUUID();
        this.eventId = eventId;
        this.customerId = customerId;
        this.orderId = orderId;
        this.channel = channel;
        this.subject = subject;
        this.body = body;
        this.sentAt = Instant.now();
    }

    /** @return notification id */
    public UUID getId() {
        return id;
    }

    /** @return id of the event that caused it */
    public UUID getEventId() {
        return eventId;
    }

    /** @return recipient */
    public String getCustomerId() {
        return customerId;
    }

    /** @return order it is about */
    public UUID getOrderId() {
        return orderId;
    }

    /** @return delivery channel */
    public String getChannel() {
        return channel;
    }

    /** @return subject line */
    public String getSubject() {
        return subject;
    }

    /** @return message text */
    public String getBody() {
        return body;
    }

    /** @return when it was sent */
    public Instant getSentAt() {
        return sentAt;
    }
}
