package dev.incidentcopilot.order;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Entry point for order-svc, the demo service that accepts orders and reserves stock.
 *
 * <p>See {@code demo-services/order-svc/README.md} for what it owns and how to run it.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class OrderApplication {

    /**
     * Starts the service.
     *
     * @param args command-line arguments passed to Spring Boot
     */
    public static void main(String[] args) {
        SpringApplication.run(OrderApplication.class, args);
    }
}
