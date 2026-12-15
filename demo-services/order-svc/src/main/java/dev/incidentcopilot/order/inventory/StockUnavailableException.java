package dev.incidentcopilot.order.inventory;

/**
 * inventory-svc answered, and said no: not enough stock or an unknown product.
 * This is a business outcome (order REJECTED), not a system failure.
 */
public class StockUnavailableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** @param message inventory-svc's explanation */
    public StockUnavailableException(String message) {
        super(message);
    }
}
