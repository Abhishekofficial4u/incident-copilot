package dev.incidentcopilot.order.order;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** One product and quantity in an order. */
@Embeddable
public class OrderLine {

    @Column(nullable = false, length = 64)
    private String sku;

    @Column(nullable = false)
    private int quantity;

    /** For JPA only. */
    protected OrderLine() {
    }

    /**
     * @param sku      product identifier
     * @param quantity units ordered
     */
    public OrderLine(String sku, int quantity) {
        this.sku = sku;
        this.quantity = quantity;
    }

    /** @return product identifier */
    public String getSku() {
        return sku;
    }

    /** @return units ordered */
    public int getQuantity() {
        return quantity;
    }
}
