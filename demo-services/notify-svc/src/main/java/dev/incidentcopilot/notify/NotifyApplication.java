package dev.incidentcopilot.notify;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for notify-svc, the demo service that tells customers about their orders.
 *
 * <p>See {@code demo-services/notify-svc/README.md} for what it owns and how to run it.
 */
@SpringBootApplication
public class NotifyApplication {

    /**
     * Starts the service.
     *
     * @param args command-line arguments passed to Spring Boot
     */
    public static void main(String[] args) {
        SpringApplication.run(NotifyApplication.class, args);
    }
}
