package dev.incidentcopilot.order.order;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A customer order. Created as {@link OrderStatus#PENDING}, then moved to exactly one final
 * status after inventory-svc answers.
 */
@Entity
@Table(name = "orders")
public class Order {

    @Id
    private UUID id;

    @Column(name = "customer_id", nullable = false, length = 64)
    private String customerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private OrderStatus status;

    @Column(name = "reservation_id")
    private UUID reservationId;

    @Column(name = "total_cents")
    private Long totalCents;

    @Column(name = "payment_method", nullable = false, length = 64)
    private String paymentMethod;

    @Column(name = "payment_id")
    private UUID paymentId;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    @Enumerated(EnumType.STRING)
    @Column(name = "failure_code", length = 32)
    private FailureCode failureCode;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /** Optimistic-lock version; null until first saved, which tells Spring Data the order is new. */
    @Version
    private Long version;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "order_line", joinColumns = @JoinColumn(name = "order_id"))
    private List<OrderLine> lines = new ArrayList<>();

    /** For JPA only. */
    protected Order() {
    }

    /**
     * Creates a pending order.
     *
     * @param customerId who placed it
     * @param lines      products and quantities
     */
    public Order(String customerId, List<OrderLine> lines) {
        this(customerId, lines, "tok_visa");
    }

    /**
     * Creates a pending order.
     *
     * @param customerId    who placed it
     * @param lines         products and quantities
     * @param paymentMethod payment token to charge, for example {@code tok_visa}
     */
    public Order(String customerId, List<OrderLine> lines, String paymentMethod) {
        this.id = UUID.randomUUID();
        this.customerId = customerId;
        this.paymentMethod = paymentMethod;
        this.status = OrderStatus.PENDING;
        this.lines = new ArrayList<>(lines);
        this.createdAt = Instant.now();
        this.updatedAt = createdAt;
    }

    /**
     * Records the stock reservation and its price; the order stays PENDING until paid.
     *
     * @param reservationId inventory reservation holding this order's stock
     * @param totalCents    price of the reserved lines, in cents
     */
    public void reserved(UUID reservationId, long totalCents) {
        this.reservationId = reservationId;
        this.totalCents = totalCents;
        this.updatedAt = Instant.now();
    }

    /** @param paymentId the authorized payment for this order */
    public void confirm(UUID paymentId) {
        this.status = OrderStatus.CONFIRMED;
        this.paymentId = paymentId;
        this.updatedAt = Instant.now();
    }

    /**
     * Marks the order rejected: a business "no" such as no stock or a declined card.
     *
     * @param code   why, for programs
     * @param reason why, for people
     */
    public void reject(FailureCode code, String reason) {
        this.status = OrderStatus.REJECTED;
        this.failureCode = code;
        this.failureReason = reason;
        this.updatedAt = Instant.now();
    }

    /**
     * Marks the order failed: a service it depends on did not answer.
     *
     * @param code   which dependency failed
     * @param reason what went wrong
     */
    public void fail(FailureCode code, String reason) {
        this.status = OrderStatus.FAILED;
        this.failureCode = code;
        this.failureReason = reason;
        this.updatedAt = Instant.now();
    }

    /** @return order id */
    public UUID getId() {
        return id;
    }

    /** @return customer id */
    public String getCustomerId() {
        return customerId;
    }

    /** @return current status */
    public OrderStatus getStatus() {
        return status;
    }

    /** @return reservation id once stock is reserved, else null */
    public UUID getReservationId() {
        return reservationId;
    }

    /** @return order total in cents once stock is reserved, else 0 */
    public long getTotalCents() {
        return totalCents == null ? 0 : totalCents;
    }

    /** @return payment token used for this order */
    public String getPaymentMethod() {
        return paymentMethod;
    }

    /** @return payment id once confirmed, else null */
    public UUID getPaymentId() {
        return paymentId;
    }

    /** @return reason for REJECTED or FAILED, else null */
    public String getFailureReason() {
        return failureReason;
    }

    /** @return machine-readable failure reason when REJECTED or FAILED, else null */
    public FailureCode getFailureCode() {
        return failureCode;
    }

    /** @return creation time */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /** @return last status change */
    public Instant getUpdatedAt() {
        return updatedAt;
    }

    /** @return products and quantities */
    public List<OrderLine> getLines() {
        return List.copyOf(lines);
    }
}
