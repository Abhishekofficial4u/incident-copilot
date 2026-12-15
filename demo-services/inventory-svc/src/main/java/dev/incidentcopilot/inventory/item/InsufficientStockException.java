package dev.incidentcopilot.inventory.item;

/**
 * Thrown when a reservation asks for more units than are available.
 * Mapped to HTTP 409 by {@code ApiExceptionHandler}.
 */
public class InsufficientStockException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String sku;
    private final int requested;
    private final int available;

    /**
     * @param sku       product that ran short
     * @param requested units asked for
     * @param available units that were available
     */
    public InsufficientStockException(String sku, int requested, int available) {
        super("Not enough stock for " + sku + ": requested " + requested + ", available " + available);
        this.sku = sku;
        this.requested = requested;
        this.available = available;
    }

    /** @return product that ran short */
    public String getSku() {
        return sku;
    }

    /** @return units asked for */
    public int getRequested() {
        return requested;
    }

    /** @return units that were available */
    public int getAvailable() {
        return available;
    }
}
