package dev.incidentcopilot.inventory.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Body of {@code POST /api/v1/reservations}.
 *
 * @param orderId order to reserve for; the same id always maps to the same reservation
 * @param lines   products and quantities, at least one
 */
public record ReserveRequest(
        @NotBlank @Size(max = 64) String orderId,
        @NotEmpty @Size(max = 50) List<@Valid Line> lines) {

    /**
     * One product and quantity.
     *
     * @param sku      product identifier
     * @param quantity units, at least 1
     */
    public record Line(@NotBlank @Size(max = 64) String sku, @Positive int quantity) {
    }
}
