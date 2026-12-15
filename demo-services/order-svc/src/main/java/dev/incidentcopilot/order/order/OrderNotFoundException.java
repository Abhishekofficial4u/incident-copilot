package dev.incidentcopilot.order.order;

import java.util.UUID;

/** Thrown when an order id does not exist. Mapped to HTTP 404. */
public class OrderNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** @param id the order id that was not found */
    public OrderNotFoundException(UUID id) {
        super("No order with id " + id);
    }
}
