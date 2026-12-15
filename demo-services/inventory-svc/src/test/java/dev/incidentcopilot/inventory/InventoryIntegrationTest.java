package dev.incidentcopilot.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import dev.incidentcopilot.inventory.api.ItemResponse;
import dev.incidentcopilot.inventory.api.ReservationResponse;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Full stack test against a real Postgres in Docker: Flyway migrations, JPA mappings,
 * row locking and HTTP. Skipped automatically when Docker is not running.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class InventoryIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired TestRestTemplate http;

    @Test
    void reserveAndReleaseRoundTrip() {
        var body = Map.of("orderId", "it-1", "lines", java.util.List.of(Map.of("sku", "SKU-MONITOR", "quantity", 2)));

        var created = http.postForEntity("/api/v1/reservations", body, ReservationResponse.class);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(created.getBody().totalCents()).isEqualTo(2 * 24999);
        assertThat(stock("SKU-MONITOR").available()).isEqualTo(118);

        var retried = http.postForEntity("/api/v1/reservations", body, ReservationResponse.class);
        assertThat(retried.getBody().id()).isEqualTo(created.getBody().id());
        assertThat(stock("SKU-MONITOR").available()).isEqualTo(118);

        http.delete("/api/v1/reservations/" + created.getBody().id());
        assertThat(stock("SKU-MONITOR").available()).isEqualTo(120);
    }

    @Test
    void shortStockReservesNothing() {
        var body = Map.of("orderId", "it-2", "lines", java.util.List.of(
                Map.of("sku", "SKU-HEADSET", "quantity", 1),
                Map.of("sku", "SKU-WEBCAM", "quantity", 6)));

        var response = http.postForEntity("/api/v1/reservations", body, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(stock("SKU-HEADSET").available()).isEqualTo(300);
        assertThat(stock("SKU-WEBCAM").available()).isEqualTo(5);
    }

    private ItemResponse stock(String sku) {
        return http.getForObject("/api/v1/inventory/" + sku, ItemResponse.class);
    }
}
