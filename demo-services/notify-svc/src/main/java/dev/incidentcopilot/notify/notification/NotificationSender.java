package dev.incidentcopilot.notify.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Delivers a notification. The demo only logs it; a real system would call an email or SMS
 * provider here (for example Amazon SES), which is why it is its own class.
 */
@Component
public class NotificationSender {

    private static final Logger log = LoggerFactory.getLogger(NotificationSender.class);

    /** @param n the notification to deliver */
    public void send(Notification n) {
        log.info("Sent {} to customer {}: \"{}\"", n.getChannel(), n.getCustomerId(), n.getSubject());
    }
}
