package dev.incidentcopilot.payment.payment;

/** Thrown when a payment cannot be found. Mapped to HTTP 404. */
public class PaymentNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** @param what the id or order id that was not found */
    public PaymentNotFoundException(String what) {
        super("No payment for " + what);
    }
}
