package dev.incidentcopilot.payment.api;

import dev.incidentcopilot.payment.payment.PaymentRequest;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code POST /api/v1/payments}.
 *
 * @param orderId       order to pay for; the same id always maps to the same payment
 * @param customerId    who is paying
 * @param amountCents   amount in cents
 * @param currency      ISO 4217 code, three capital letters
 * @param paymentMethod test payment token such as {@code tok_visa}; never a card number
 */
public record AuthorizePaymentRequest(
        @NotBlank @Size(max = 64) String orderId,
        @NotBlank @Size(max = 64) String customerId,
        @Positive long amountCents,
        @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency,
        @NotBlank @Pattern(regexp = "tok_[a-z_]{1,58}", message = "must be a payment token such as tok_visa")
        String paymentMethod) {

    /** @return the service-layer request */
    public PaymentRequest toRequest() {
        return new PaymentRequest(orderId, customerId, amountCents, currency, paymentMethod);
    }
}
