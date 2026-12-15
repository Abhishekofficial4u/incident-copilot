package dev.incidentcopilot.notify.api;

import dev.incidentcopilot.notify.notification.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Read-only view of sent notifications, for support staff and tests. */
@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "Notifications", description = "Notifications sent to customers")
public class NotificationController {

    private final NotificationService service;

    /** @param service notification logic */
    public NotificationController(NotificationService service) {
        this.service = service;
    }

    /**
     * @param customerId customer id
     * @return notifications sent to that customer, newest first
     */
    @GetMapping
    @Operation(summary = "List notifications sent to a customer")
    public List<NotificationResponse> forCustomer(@RequestParam String customerId) {
        return service.forCustomer(customerId).stream().map(NotificationResponse::from).toList();
    }
}
