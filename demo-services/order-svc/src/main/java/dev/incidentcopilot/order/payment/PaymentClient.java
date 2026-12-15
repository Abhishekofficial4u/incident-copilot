package dev.incidentcopilot.order.payment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Calls payment-svc and turns its answers into two outcomes:
 * {@link PaymentDeclinedException} (a "no") or {@link PaymentUnavailableException} (no answer).
 */
@Component
public class PaymentClient {

    private final RestClient http;
    private final ObjectMapper json;
    private final String currency;

    /**
     * @param paymentRestClient client configured in {@link PaymentClientConfig}
     * @param json              JSON mapper, used to read problem details
     * @param properties        currency setting
     */
    public PaymentClient(RestClient paymentRestClient, ObjectMapper json, PaymentClientProperties properties) {
        this.http = paymentRestClient;
        this.json = json;
        this.currency = properties.currency();
    }

    /**
     * Charges an order. Safe to retry: payment-svc returns the same payment for the same order id.
     *
     * @param orderId       order to charge
     * @param customerId    who pays
     * @param amountCents   amount in cents
     * @param paymentMethod payment token, for example {@code tok_visa}
     * @return the payment id
     * @throws PaymentDeclinedException    if the card is declined
     * @throws PaymentUnavailableException if payment-svc times out, is down, or errors
     */
    public UUID charge(String orderId, String customerId, long amountCents, String paymentMethod) {
        var body = new ChargeRequest(orderId, customerId, amountCents, currency, paymentMethod);
        try {
            PaymentResult result = http.post()
                    .uri("/api/v1/payments")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .onStatus(s -> s.value() == HttpStatus.PAYMENT_REQUIRED.value(), (request, response) -> {
                        JsonNode problem = json.readTree(response.getBody());
                        throw new PaymentDeclinedException(problem.path("declineReason").asText("unknown"));
                    })
                    .body(PaymentResult.class);
            if (result == null || result.id() == null) {
                throw new PaymentUnavailableException("payment-svc returned an empty payment", null);
            }
            return result.id();
        } catch (RestClientException e) {
            Throwable cause = e.getMostSpecificCause();
            String reason = cause.getMessage() == null
                    ? cause.getClass().getSimpleName()
                    : cause.getClass().getSimpleName() + ": " + cause.getMessage();
            throw new PaymentUnavailableException("payment-svc call failed: " + reason, e);
        }
    }

    /** Request body sent to payment-svc. */
    record ChargeRequest(String orderId, String customerId, long amountCents, String currency,
            String paymentMethod) {
    }

    /** The part of payment-svc's response this service needs. */
    record PaymentResult(UUID id, String status) {
    }
}
