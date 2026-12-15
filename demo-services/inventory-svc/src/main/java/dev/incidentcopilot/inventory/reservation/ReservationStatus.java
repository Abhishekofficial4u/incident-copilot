package dev.incidentcopilot.inventory.reservation;

/** Lifecycle of a reservation. */
public enum ReservationStatus {
    /** Units are held for the order. */
    ACTIVE,
    /** Units were returned to available stock. */
    RELEASED
}
