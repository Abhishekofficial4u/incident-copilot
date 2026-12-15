package dev.incidentcopilot.notify.notification;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Database access for {@link Notification}. */
public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    /**
     * @param eventId event id
     * @return true if a notification was already sent for that event
     */
    boolean existsByEventId(UUID eventId);

    /**
     * @param customerId customer id
     * @return that customer's notifications, newest first
     */
    List<Notification> findByCustomerIdOrderBySentAtDesc(String customerId);
}
