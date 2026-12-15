package dev.incidentcopilot.inventory.item;

/** Thrown when a SKU does not exist. Mapped to HTTP 404. */
public class ItemNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** @param sku the SKU that was not found */
    public ItemNotFoundException(String sku) {
        super("No inventory item with SKU " + sku);
    }
}
