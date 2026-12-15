package dev.incidentcopilot.order.inventory;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.incidentcopilot.order.order.OrderLine;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Calls inventory-svc's reservation API and turns its answers into two clear outcomes:
 * {@link StockUnavailableException} (a "no") or {@link InventoryUnavailableException} (no answer).
 */
@Component
public class InventoryClient {

    private final RestClient http;
    private final ObjectMapper json;

    /**
     * @param inventoryRestClient client configured in {@link InventoryClientConfig}
     * @param json                JSON mapper, used to read problem details
     */
    public InventoryClient(RestClient inventoryRestClient, ObjectMapper json) {
        this.http = inventoryRestClient;
        this.json = json;
    }

    /**
     * Reserves stock. Safe to retry: inventory-svc returns the same reservation for the same order id.
     *
     * @param orderId order to reserve for
     * @param lines   products and quantities
     * @return the reservation id and total price
     * @throws StockUnavailableException     if stock is short or a product is unknown
     * @throws InventoryUnavailableException if inventory-svc times out, is down, or errors
     */
    public Reservation reserve(String orderId, List<OrderLine> lines) {
        var body = new ReserveRequest(orderId,
                lines.stream().map(l -> new ReserveRequest.Line(l.getSku(), l.getQuantity())).toList());
        try {
            ReservationResult result = http.post()
                    .uri("/api/v1/reservations")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .onStatus(s -> s.value() == HttpStatus.CONFLICT.value() || s.value() == HttpStatus.NOT_FOUND.value(),
                            (request, response) -> {
                                throw new StockUnavailableException(problemDetail(response));
                            })
                    .body(ReservationResult.class);
            if (result == null || result.id() == null) {
                throw new InventoryUnavailableException("inventory-svc returned an empty reservation", null);
            }
            return new Reservation(result.id(), result.totalCents());
        } catch (RestClientException e) {
            throw new InventoryUnavailableException("inventory-svc call failed: " + describe(e), e);
        }
    }

    /**
     * Returns a reservation's stock, for example when payment fails. Safe to repeat.
     *
     * @param reservationId the reservation to release
     * @throws InventoryUnavailableException if inventory-svc cannot be reached
     */
    public void release(UUID reservationId) {
        try {
            http.delete().uri("/api/v1/reservations/{id}", reservationId).retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            throw new InventoryUnavailableException("inventory-svc release failed: " + describe(e), e);
        }
    }

    /**
     * Names the underlying cause, for example "ConnectException" or
     * "HttpTimeoutException: request timed out". Low-level network errors often have no
     * message, so the exception type is what tells a reader (and later the copilot) what happened.
     */
    private static String describe(RestClientException e) {
        Throwable cause = e.getMostSpecificCause();
        String type = cause.getClass().getSimpleName();
        return cause.getMessage() == null ? type : type + ": " + cause.getMessage();
    }

    private String problemDetail(ClientHttpResponse response) throws IOException {
        JsonNode node = json.readTree(response.getBody());
        return node.hasNonNull("detail") ? node.get("detail").asText() : "Stock unavailable";
    }

    /** Request body sent to inventory-svc. */
    record ReserveRequest(String orderId, List<Line> lines) {
        record Line(String sku, int quantity) {
        }
    }

    /** The part of inventory-svc's response this service needs. */
    record ReservationResult(UUID id, String status, long totalCents) {
    }
}
