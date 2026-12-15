package dev.incidentcopilot.inventory.reservation;

import java.util.UUID;

/** Thrown when a reservation id does not exist. Mapped to HTTP 404. */
public class ReservationNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** @param id the reservation id that was not found */
    public ReservationNotFoundException(UUID id) {
        super("No reservation with id " + id);
    }
}
