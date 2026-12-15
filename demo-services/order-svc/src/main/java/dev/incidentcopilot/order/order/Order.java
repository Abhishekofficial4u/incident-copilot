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

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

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
        this.id = UUID.randomUUID();
        this.customerId = customerId;
        this.status = OrderStatus.PENDING;
        this.lines = new ArrayList<>(lines);
        this.createdAt = Instant.now();
        this.updatedAt = createdAt;
    }

    /** @param reservationId the inventory reservation holding this order's stock */
    public void confirm(UUID reservationId) {
        this.status = OrderStatus.CONFIRMED;
        this.reservationId = reservationId;
        this.updatedAt = Instant.now();
    }

    /** @param reason why stock could not be reserved */
    public void reject(String reason) {
        this.status = OrderStatus.REJECTED;
        this.failureReason = reason;
        this.updatedAt = Instant.now();
    }

    /** @param reason what went wrong talking to inventory-svc */
    public void fail(String reason) {
        this.status = OrderStatus.FAILED;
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

    /** @return reservation id once confirmed, else null */
    public UUID getReservationId() {
        return reservationId;
    }

    /** @return reason for REJECTED or FAILED, else null */
    public String getFailureReason() {
        return failureReason;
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
