package dev.incidentcopilot.payment.payment;

/** Builds payments for tests in other packages (the factory methods are package-private). */
public final class PaymentTestData {

    private PaymentTestData() {
    }

    /**
     * @param orderId order id
     * @return an authorized payment
     */
    public static Payment authorized(String orderId) {
        return Payment.authorized(new PaymentRequest(orderId, "c-1", 5998, "USD", "tok_visa"), "AUTH-000001");
    }

    /**
     * @param orderId order id
     * @param reason  decline code
     * @return a declined payment
     */
    public static Payment declined(String orderId, String reason) {
        return Payment.declined(new PaymentRequest(orderId, "c-1", 5998, "USD", "tok_decline"), reason);
    }
}
