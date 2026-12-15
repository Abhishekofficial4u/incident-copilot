package dev.incidentcopilot.inventory.api;

import dev.incidentcopilot.inventory.reservation.Reservation;
import dev.incidentcopilot.inventory.reservation.ReservationStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * A reservation, as returned by the API.
 *
 * @param id        reservation id
 * @param orderId   order the stock is held for
 * @param status    ACTIVE or RELEASED
 * @param lines     products and quantities held
 * @param createdAt when the reservation was made
 */
public record ReservationResponse(
        UUID id, String orderId, ReservationStatus status, List<ReserveRequest.Line> lines, Instant createdAt) {

    /**
     * @param r entity to convert
     * @return API representation
     */
    public static ReservationResponse from(Reservation r) {
        var lines = r.getLines().stream()
                .map(l -> new ReserveRequest.Line(l.getSku(), l.getQuantity()))
                .toList();
        return new ReservationResponse(r.getId(), r.getOrderId(), r.getStatus(), lines, r.getCreatedAt());
    }
}
