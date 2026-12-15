package dev.incidentcopilot.payment.payment;

/**
 * What to charge, as the service layer sees it.
 *
 * @param orderId       order being paid for; one payment per order
 * @param customerId    who is paying
 * @param amountCents   amount in cents, greater than zero
 * @param currency      ISO 4217 code, for example USD
 * @param paymentMethod payment method token (test tokens such as {@code tok_visa}); never a card number
 */
public record PaymentRequest(String orderId, String customerId, long amountCents, String currency,
        String paymentMethod) {
}
