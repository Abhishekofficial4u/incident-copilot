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

    /** Unit price when the stock was reserved, so later price changes do not alter the order. */
    @Column(name = "unit_price_cents", nullable = false)
    private long unitPriceCents;

    /** For JPA only. */
    protected ReservationLine() {
    }

    /**
     * @param sku      product identifier
     * @param quantity units reserved
     */
    public ReservationLine(String sku, int quantity) {
        this(sku, quantity, 0);
    }

    /**
     * @param sku            product identifier
     * @param quantity       units reserved
     * @param unitPriceCents price of one unit in cents at reservation time
     */
    public ReservationLine(String sku, int quantity, long unitPriceCents) {
        this.sku = sku;
        this.quantity = quantity;
        this.unitPriceCents = unitPriceCents;
    }

    /** @return product identifier */
    public String getSku() {
        return sku;
    }

    /** @return units reserved */
    public int getQuantity() {
        return quantity;
    }

    /** @return unit price in cents at reservation time */
    public long getUnitPriceCents() {
        return unitPriceCents;
    }

    /** @return quantity times unit price, in cents */
    public long getLineTotalCents() {
        return quantity * unitPriceCents;
    }
}
