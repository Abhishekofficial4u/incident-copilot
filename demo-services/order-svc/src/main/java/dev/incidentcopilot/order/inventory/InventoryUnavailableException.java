package dev.incidentcopilot.order.inventory;

/**
 * inventory-svc could not give an answer: timeout, connection refused, or a 5xx.
 * This is a system failure (order FAILED, HTTP 503) and exactly what the copilot should detect.
 */
public class InventoryUnavailableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * @param message what went wrong
     * @param cause   underlying HTTP error
     */
    public InventoryUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
