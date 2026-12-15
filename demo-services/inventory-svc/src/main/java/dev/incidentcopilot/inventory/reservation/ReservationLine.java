package dev.incidentcopilot.inventory.reservation;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** One product and quantity inside a reservation. */
@Embeddable
public class ReservationLine {

    @Column(nullable = false, length = 64)
    private String sku;

    @Column(nullable = false)
    private int quantity;

    /** For JPA only. */
    protected ReservationLine() {
    }

    /**
     * @param sku      product identifier
     * @param quantity units reserved
     */
    public ReservationLine(String sku, int quantity) {
        this.sku = sku;
        this.quantity = quantity;
    }

    /** @return product identifier */
    public String getSku() {
        return sku;
    }

    /** @return units reserved */
    public int getQuantity() {
        return quantity;
    }
}
