package dev.incidentcopilot.notify.notification;

import dev.incidentcopilot.notify.consumer.OrderConfirmedEvent;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Turns order events into customer notifications, at most once per event. */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notifications;
    private final NotificationSender sender;

    /**
     * @param notifications notification repository
     * @param sender        delivery channel
     */
    public NotificationService(NotificationRepository notifications, NotificationSender sender) {
        this.notifications = notifications;
        this.sender = sender;
    }

    /**
     * Sends an order confirmation, unless one was already sent for this event.
     *
     * @param event the confirmed order
     * @return true if a notification was sent, false if the event was a duplicate
     */
    @Transactional
    public boolean orderConfirmed(OrderConfirmedEvent event) {
        if (notifications.existsByEventId(event.eventId())) {
            log.info("Event {} already handled, skipping duplicate", event.eventId());
            return false;
        }
        String subject = "Your order " + shortId(event) + " is confirmed";
        String body = String.format(Locale.ROOT, "Thanks for your order. %d item(s), total %s %.2f.",
                event.lines().stream().mapToInt(OrderConfirmedEvent.Line::quantity).sum(),
                event.currency(), event.totalCents() / 100.0);
        Notification n = notifications.save(
                new Notification(event.eventId(), event.customerId(), event.orderId(), "EMAIL", subject, body));
        sender.send(n);
        return true;
    }

    /**
     * @param customerId customer id
     * @return notifications sent to that customer, newest first
     */
    @Transactional(readOnly = true)
    public List<Notification> forCustomer(String customerId) {
        return notifications.findByCustomerIdOrderBySentAtDesc(customerId);
    }

    private static String shortId(OrderConfirmedEvent event) {
        return event.orderId().toString().substring(0, 8);
    }
}
