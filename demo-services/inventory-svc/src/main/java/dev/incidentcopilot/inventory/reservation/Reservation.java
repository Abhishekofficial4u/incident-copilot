package dev.incidentcopilot.inventory.reservation;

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
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Stock held for one order. There is at most one reservation per order id, which makes
 * reserving idempotent: a retried request returns the existing reservation.
 */
@Entity
@Table(name = "reservation")
public class Reservation {

    @Id
    private UUID id;

    @Column(name = "order_id", nullable = false, unique = true, length = 64)
    private String orderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ReservationStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "reservation_line", joinColumns = @JoinColumn(name = "reservation_id"))
    private List<ReservationLine> lines = new ArrayList<>();

    /** For JPA only. */
    protected Reservation() {
    }

    /**
     * Creates an active reservation.
     *
     * @param orderId the order this stock is held for
     * @param lines   products and quantities held
     */
    public Reservation(String orderId, List<ReservationLine> lines) {
        this.id = UUID.randomUUID();
        this.orderId = orderId;
        this.status = ReservationStatus.ACTIVE;
        this.createdAt = Instant.now();
        this.lines = new ArrayList<>(lines);
    }

    /** Marks the reservation released. Stock is returned by {@link ReservationService}. */
    void markReleased() {
        this.status = ReservationStatus.RELEASED;
    }

    /** @return reservation id */
    public UUID getId() {
        return id;
    }

    /** @return the order this stock is held for */
    public String getOrderId() {
        return orderId;
    }

    /** @return current status */
    public ReservationStatus getStatus() {
        return status;
    }

    /** @return when the reservation was created */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /** @return products and quantities held */
    public List<ReservationLine> getLines() {
        return List.copyOf(lines);
    }

    /** @return sum of all line totals, in cents; what the customer will be charged */
    public long getTotalCents() {
        return lines.stream().mapToLong(ReservationLine::getLineTotalCents).sum();
    }
}
