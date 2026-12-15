package dev.incidentcopilot.inventory.item;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * Stock for one product, identified by its SKU.
 *
 * <p>{@code available} is what can still be sold; {@code reserved} is held for orders that
 * are not yet shipped. Reserving moves units from available to reserved; releasing moves
 * them back.
 */
@Entity
@Table(name = "inventory_item")
public class InventoryItem {

    @Id
    @Column(length = 64)
    private String sku;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(name = "available_qty", nullable = false)
    private int available;

    @Column(name = "reserved_qty", nullable = false)
    private int reserved;

    /** Price of one unit in the smallest currency unit (cents), so no floating-point rounding. */
    @Column(name = "price_cents", nullable = false)
    private long priceCents;

    /** Optimistic-lock version; guards against lost updates outside locked reads. */
    @Version
    private long version;

    /** For JPA only. */
    protected InventoryItem() {
    }

    /**
     * Creates a stock record.
     *
     * @param sku       product identifier
     * @param name      human-readable product name
     * @param available units available to sell
     */
    public InventoryItem(String sku, String name, int available) {
        this(sku, name, available, 0);
    }

    /**
     * Creates a stock record with a price.
     *
     * @param sku        product identifier
     * @param name       human-readable product name
     * @param available  units available to sell
     * @param priceCents price of one unit in cents
     */
    public InventoryItem(String sku, String name, int available, long priceCents) {
        this.sku = sku;
        this.name = name;
        this.available = available;
        this.priceCents = priceCents;
    }

    /**
     * Moves units from available to reserved.
     *
     * @param quantity units to reserve, greater than zero
     * @throws InsufficientStockException if fewer than {@code quantity} units are available
     */
    public void reserve(int quantity) {
        if (quantity > available) {
            throw new InsufficientStockException(sku, quantity, available);
        }
        available -= quantity;
        reserved += quantity;
    }

    /**
     * Adds newly received units to available stock.
     *
     * @param quantity units received, greater than zero
     */
    public void restock(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
        available += quantity;
    }

    /**
     * Moves units from reserved back to available, for example when an order is cancelled.
     *
     * @param quantity units to release
     */
    public void release(int quantity) {
        int toRelease = Math.min(quantity, reserved);
        reserved -= toRelease;
        available += toRelease;
    }

    /** @return product identifier */
    public String getSku() {
        return sku;
    }

    /** @return product name */
    public String getName() {
        return name;
    }

    /** @return units available to sell */
    public int getAvailable() {
        return available;
    }

    /** @return price of one unit in cents */
    public long getPriceCents() {
        return priceCents;
    }

    /** @return units held for open reservations */
    public int getReserved() {
        return reserved;
    }
}
