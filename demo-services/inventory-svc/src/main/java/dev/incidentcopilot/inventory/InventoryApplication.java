package dev.incidentcopilot.inventory;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for inventory-svc, the demo service that owns stock levels and reservations.
 *
 * <p>See {@code demo-services/inventory-svc/README.md} for what it owns and how to run it.
 */
@SpringBootApplication
public class InventoryApplication {

    /**
     * Starts the service.
     *
     * @param args command-line arguments passed to Spring Boot
     */
    public static void main(String[] args) {
        SpringApplication.run(InventoryApplication.class, args);
    }
}
