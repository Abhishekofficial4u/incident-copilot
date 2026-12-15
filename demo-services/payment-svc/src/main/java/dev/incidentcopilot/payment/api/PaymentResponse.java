package dev.incidentcopilot.payment.api;

import dev.incidentcopilot.payment.payment.Payment;
import dev.incidentcopilot.payment.payment.PaymentStatus;
import java.time.Instant;
import java.util.UUID;

/**
 * A payment, as returned by the API.
 *
 * @param id            payment id
 * @param orderId       order paid for
 * @param customerId    customer
 * @param amountCents   amount in cents
 * @param currency      ISO 4217 code
 * @param status        AUTHORIZED or DECLINED
 * @param authCode      gateway authorization code, when authorized
 * @param declineReason gateway decline code, when declined
 * @param createdAt     when the attempt was made
 */
public record PaymentResponse(UUID id, String orderId, String customerId, long amountCents, String currency,
        PaymentStatus status, String authCode, String declineReason, Instant createdAt) {

    /**
     * @param p entity to convert
     * @return API representation
     */
    public static PaymentResponse from(Payment p) {
        return new PaymentResponse(p.getId(), p.getOrderId(), p.getCustomerId(), p.getAmountCents(),
                p.getCurrency(), p.getStatus(), p.getAuthCode(), p.getDeclineReason(), p.getCreatedAt());
    }
}
