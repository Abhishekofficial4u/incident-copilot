package dev.incidentcopilot.inventory.api;

import dev.incidentcopilot.inventory.reservation.Reservation;
import dev.incidentcopilot.inventory.reservation.ReservationStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * A reservation, as returned by the API.
 *
 * @param id         reservation id
 * @param orderId    order the stock is held for
 * @param status     ACTIVE or RELEASED
 * @param lines      products, quantities and prices held
 * @param totalCents sum of all lines, in cents; what the order should be charged
 * @param createdAt  when the reservation was made
 */
public record ReservationResponse(
        UUID id, String orderId, ReservationStatus status, List<Line> lines, long totalCents, Instant createdAt) {

    /**
     * One reserved product.
     *
     * @param sku            product identifier
     * @param quantity       units reserved
     * @param unitPriceCents price of one unit in cents at reservation time
     */
    public record Line(String sku, int quantity, long unitPriceCents) {
    }

    /**
     * @param r entity to convert
     * @return API representation
     */
    public static ReservationResponse from(Reservation r) {
        var lines = r.getLines().stream()
                .map(l -> new Line(l.getSku(), l.getQuantity(), l.getUnitPriceCents()))
                .toList();
        return new ReservationResponse(r.getId(), r.getOrderId(), r.getStatus(), lines, r.getTotalCents(),
                r.getCreatedAt());
    }
}
