package dev.incidentcopilot.order.order;

/**
 * Machine-readable reason an order did not complete. The free-text failure reason explains it
 * to people; this code lets programs (dashboards, the incident copilot) group failures.
 */
public enum FailureCode {
    /** Not enough stock, or an unknown product (REJECTED). */
    OUT_OF_STOCK,
    /** The card was declined (REJECTED). */
    PAYMENT_DECLINED,
    /** inventory-svc did not answer (FAILED). */
    INVENTORY_UNAVAILABLE,
    /** payment-svc did not answer (FAILED). */
    PAYMENT_UNAVAILABLE
}
