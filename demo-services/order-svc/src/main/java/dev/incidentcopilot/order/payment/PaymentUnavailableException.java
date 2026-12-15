package dev.incidentcopilot.order.payment;

/** payment-svc could not answer: timeout, connection refused or a 5xx (order FAILED). */
public class PaymentUnavailableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * @param message what went wrong
     * @param cause   underlying HTTP error, may be null
     */
    public PaymentUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
