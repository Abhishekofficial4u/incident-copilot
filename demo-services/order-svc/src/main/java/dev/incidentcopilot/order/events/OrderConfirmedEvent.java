package dev.incidentcopilot.order.events;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Published to Kafka topic {@code orders.events} when an order is confirmed. Consumed by
 * notify-svc. Every event carries an id, a type, a schema version and a timestamp, so
 * consumers can deduplicate and evolve safely.
 *
 * @param eventId       unique id of this event; consumers use it to ignore duplicates
 * @param eventType     always {@code OrderConfirmed}
 * @param schemaVersion version of this payload's shape
 * @param occurredAt    when the order was confirmed
 * @param orderId       the order
 * @param customerId    who placed it
 * @param totalCents    amount charged, in cents
 * @param currency      ISO 4217 code
 * @param lines         products and quantities
 */
public record OrderConfirmedEvent(
        UUID eventId, String eventType, int schemaVersion, Instant occurredAt,
        UUID orderId, String customerId, long totalCents, String currency, List<Line> lines) {

    /** Event type name. */
    public static final String TYPE = "OrderConfirmed";

    /**
     * @param sku      product
     * @param quantity units
     */
    public record Line(String sku, int quantity) {
    }
}
