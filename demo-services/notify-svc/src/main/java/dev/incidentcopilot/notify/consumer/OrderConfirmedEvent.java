package dev.incidentcopilot.notify.consumer;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * The {@code OrderConfirmed} event published by order-svc to {@code orders.events}.
 * Unknown fields are ignored, so order-svc can add fields without breaking this consumer.
 *
 * @param eventId       unique event id, used to ignore duplicates
 * @param eventType     {@code OrderConfirmed}
 * @param schemaVersion payload version
 * @param occurredAt    when the order was confirmed
 * @param orderId       the order
 * @param customerId    who placed it
 * @param totalCents    amount charged, in cents
 * @param currency      ISO 4217 code
 * @param lines         products and quantities
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderConfirmedEvent(
        UUID eventId, String eventType, int schemaVersion, Instant occurredAt,
        UUID orderId, String customerId, long totalCents, String currency, List<Line> lines) {

    /**
     * @param sku      product
     * @param quantity units
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Line(String sku, int quantity) {
    }
}
