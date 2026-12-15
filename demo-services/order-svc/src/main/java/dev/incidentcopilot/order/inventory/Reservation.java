package dev.incidentcopilot.order.inventory;

import java.util.UUID;

/**
 * The part of an inventory-svc reservation that order-svc needs.
 *
 * @param id         reservation id
 * @param totalCents price of the reserved lines, in cents; the amount to charge
 */
public record Reservation(UUID id, long totalCents) {
}
