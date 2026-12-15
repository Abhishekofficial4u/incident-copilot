package dev.incidentcopilot.notify.api;

import dev.incidentcopilot.notify.notification.Notification;
import java.time.Instant;
import java.util.UUID;

/**
 * A notification, as returned by the API.
 *
 * @param id         notification id
 * @param eventId    event that caused it
 * @param customerId recipient
 * @param orderId    order it is about
 * @param channel    delivery channel
 * @param subject    subject line
 * @param body       message text
 * @param sentAt     when it was sent
 */
public record NotificationResponse(UUID id, UUID eventId, String customerId, UUID orderId, String channel,
        String subject, String body, Instant sentAt) {

    /**
     * @param n entity to convert
     * @return API representation
     */
    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(n.getId(), n.getEventId(), n.getCustomerId(), n.getOrderId(),
                n.getChannel(), n.getSubject(), n.getBody(), n.getSentAt());
    }
}
