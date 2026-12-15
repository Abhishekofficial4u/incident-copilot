package dev.incidentcopilot.payment.payment;

/** Outcome of a payment attempt. */
public enum PaymentStatus {
    /** The gateway approved the charge. */
    AUTHORIZED,
    /** The gateway refused the charge (a business answer, not a failure). */
    DECLINED
}
