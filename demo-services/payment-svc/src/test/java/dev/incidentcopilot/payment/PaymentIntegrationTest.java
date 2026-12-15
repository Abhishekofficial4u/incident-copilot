package dev.incidentcopilot.payment;

import static org.assertj.core.api.Assertions.assertThat;

import dev.incidentcopilot.payment.api.PaymentResponse;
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

/** Real Postgres: migration, unique order id, and the full HTTP round trip. Skipped without Docker. */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "payment.gateway.latency=0ms")
class PaymentIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired TestRestTemplate http;

    @Test
    void authorizeIsIdempotentPerOrder() {
        var body = Map.of("orderId", "it-1", "customerId", "c-1", "amountCents", 2999,
                "currency", "USD", "paymentMethod", "tok_visa");

        var first = http.postForEntity("/api/v1/payments", body, PaymentResponse.class);
        var second = http.postForEntity("/api/v1/payments", body, PaymentResponse.class);

        assertThat(first.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(second.getBody().id()).isEqualTo(first.getBody().id());
        assertThat(http.getForObject("/api/v1/payments?orderId=it-1", PaymentResponse.class).authCode())
                .isEqualTo(first.getBody().authCode());
    }

    @Test
    void declineIsRecorded() {
        var body = Map.of("orderId", "it-2", "customerId", "c-1", "amountCents", 2999,
                "currency", "USD", "paymentMethod", "tok_insufficient_funds");

        var response = http.postForEntity("/api/v1/payments", body, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.PAYMENT_REQUIRED);
        assertThat(http.getForObject("/api/v1/payments?orderId=it-2", PaymentResponse.class).declineReason())
                .isEqualTo("insufficient_funds");
    }
}
