package dev.incidentcopilot.order.order;

/** Lifecycle of an order. */
public enum OrderStatus {
    /** Saved, stock not yet reserved. */
    PENDING,
    /** Stock reserved; the order will be fulfilled. */
    CONFIRMED,
    /** Not enough stock; nothing was reserved. */
    REJECTED,
    /** inventory-svc could not be reached or failed; the customer may retry. */
    FAILED
}
