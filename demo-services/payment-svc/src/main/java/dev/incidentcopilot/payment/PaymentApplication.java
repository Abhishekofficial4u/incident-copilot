package dev.incidentcopilot.payment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Entry point for payment-svc, the demo service that authorizes payments for orders.
 *
 * <p>See {@code demo-services/payment-svc/README.md} for what it owns and how to run it.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class PaymentApplication {

    /**
     * Starts the service.
     *
     * @param args command-line arguments passed to Spring Boot
     */
    public static void main(String[] args) {
        SpringApplication.run(PaymentApplication.class, args);
    }
}
