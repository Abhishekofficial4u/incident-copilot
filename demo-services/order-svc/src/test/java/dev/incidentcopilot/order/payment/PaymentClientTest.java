package dev.incidentcopilot.order.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class PaymentClientTest {

    MockRestServiceServer server;
    PaymentClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://payment");
        server = MockRestServiceServer.bindTo(builder).build();
        var props = new PaymentClientProperties(URI.create("http://payment"), Duration.ofSeconds(1),
                Duration.ofSeconds(3), "USD");
        client = new PaymentClient(builder.build(), new ObjectMapper(), props);
    }

    @Test
    void returnsPaymentIdWhenAuthorized() {
        UUID id = UUID.randomUUID();
        server.expect(requestTo("http://payment/api/v1/payments"))
                .andExpect(jsonPath("$.amountCents").value(5998))
                .andExpect(jsonPath("$.currency").value("USD"))
                .andRespond(withSuccess("{\"id\":\"" + id + "\",\"status\":\"AUTHORIZED\"}",
                        MediaType.APPLICATION_JSON));

        assertThat(client.charge("o-1", "c-1", 5998, "tok_visa")).isEqualTo(id);
    }

    @Test
    void declineBecomesPaymentDeclined() {
        server.expect(requestTo("http://payment/api/v1/payments"))
                .andRespond(withStatus(HttpStatus.PAYMENT_REQUIRED).contentType(MediaType.APPLICATION_PROBLEM_JSON)
                        .body("{\"title\":\"Payment declined\",\"declineReason\":\"insufficient_funds\"}"));

        assertThatThrownBy(() -> client.charge("o-1", "c-1", 5998, "tok_insufficient_funds"))
                .isInstanceOf(PaymentDeclinedException.class)
                .extracting("declineReason").isEqualTo("insufficient_funds");
    }

    @Test
    void serverErrorBecomesPaymentUnavailable() {
        server.expect(requestTo("http://payment/api/v1/payments")).andRespond(withServerError());

        assertThatThrownBy(() -> client.charge("o-1", "c-1", 5998, "tok_visa"))
                .isInstanceOf(PaymentUnavailableException.class)
                .hasMessageStartingWith("payment-svc call failed: InternalServerError");
    }
}
