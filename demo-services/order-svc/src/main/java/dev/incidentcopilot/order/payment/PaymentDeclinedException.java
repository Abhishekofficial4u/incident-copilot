package dev.incidentcopilot.order.payment;

/** payment-svc answered and the card was declined: a business outcome (order REJECTED). */
public class PaymentDeclinedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String declineReason;

    /** @param declineReason gateway decline code, for example {@code card_declined} */
    public PaymentDeclinedException(String declineReason) {
        super("Payment declined: " + declineReason);
        this.declineReason = declineReason;
    }

    /** @return gateway decline code */
    public String getDeclineReason() {
        return declineReason;
    }
}
