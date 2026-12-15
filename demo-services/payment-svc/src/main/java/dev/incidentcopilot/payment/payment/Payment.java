package dev.incidentcopilot.payment.payment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

/**
 * One payment attempt for an order. There is at most one per order id, which makes
 * authorizing idempotent: a retried request returns the existing payment and never charges twice.
 */
@Entity
@Table(name = "payment")
public class Payment {

    @Id
    private UUID id;

    @Column(name = "order_id", nullable = false, unique = true, length = 64)
    private String orderId;

    @Column(name = "customer_id", nullable = false, length = 64)
    private String customerId;

    @Column(name = "amount_cents", nullable = false)
    private long amountCents;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "payment_method", nullable = false, length = 64)
    private String paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private PaymentStatus status;

    @Column(name = "auth_code", length = 32)
    private String authCode;

    @Column(name = "decline_reason", length = 64)
    private String declineReason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    /** Optimistic-lock version; null until first saved, which tells Spring Data the payment is new. */
    @Version
    private Long version;

    /** For JPA only. */
    protected Payment() {
    }

    private Payment(String orderId, String customerId, long amountCents, String currency, String paymentMethod,
            PaymentStatus status, String authCode, String declineReason) {
        this.id = UUID.randomUUID();
        this.orderId = orderId;
        this.customerId = customerId;
        this.amountCents = amountCents;
        this.currency = currency;
        this.paymentMethod = paymentMethod;
        this.status = status;
        this.authCode = authCode;
        this.declineReason = declineReason;
        this.createdAt = Instant.now();
    }

    /**
     * @param request  what was asked
     * @param authCode the gateway's authorization code
     * @return an authorized payment
     */
    static Payment authorized(PaymentRequest request, String authCode) {
        return new Payment(request.orderId(), request.customerId(), request.amountCents(), request.currency(),
                request.paymentMethod(), PaymentStatus.AUTHORIZED, authCode, null);
    }

    /**
     * @param request what was asked
     * @param reason  the gateway's decline code, for example {@code card_declined}
     * @return a declined payment
     */
    static Payment declined(PaymentRequest request, String reason) {
        return new Payment(request.orderId(), request.customerId(), request.amountCents(), request.currency(),
                request.paymentMethod(), PaymentStatus.DECLINED, null, reason);
    }

    /** @return payment id */
    public UUID getId() {
        return id;
    }

    /** @return order paid for */
    public String getOrderId() {
        return orderId;
    }

    /** @return customer paying */
    public String getCustomerId() {
        return customerId;
    }

    /** @return amount in cents */
    public long getAmountCents() {
        return amountCents;
    }

    /** @return ISO 4217 currency code */
    public String getCurrency() {
        return currency;
    }

    /** @return payment method token, never a real card number */
    public String getPaymentMethod() {
        return paymentMethod;
    }

    /** @return AUTHORIZED or DECLINED */
    public PaymentStatus getStatus() {
        return status;
    }

    /** @return gateway authorization code when authorized, else null */
    public String getAuthCode() {
        return authCode;
    }

    /** @return gateway decline code when declined, else null */
    public String getDeclineReason() {
        return declineReason;
    }

    /** @return when the attempt was made */
    public Instant getCreatedAt() {
        return createdAt;
    }
}
