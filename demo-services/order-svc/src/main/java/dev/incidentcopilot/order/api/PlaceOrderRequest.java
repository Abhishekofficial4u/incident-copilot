package dev.incidentcopilot.order.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Body of {@code POST /api/v1/orders}.
 *
 * @param customerId    who is ordering
 * @param lines         products and quantities, at least one
 * @param paymentMethod payment token such as {@code tok_visa}; defaults to {@code tok_visa}.
 *                      Test tokens {@code tok_decline} and {@code tok_insufficient_funds} are declined.
 */
public record PlaceOrderRequest(
        @NotBlank @Size(max = 64) String customerId,
        @NotEmpty @Size(max = 50) List<@Valid Line> lines,
        @Pattern(regexp = "tok_[a-z_]{1,58}", message = "must be a payment token such as tok_visa")
        String paymentMethod) {

    /** @return the payment token, or {@code tok_visa} when none was given */
    public String paymentMethodOrDefault() {
        return paymentMethod == null ? "tok_visa" : paymentMethod;
    }

    /**
     * One product and quantity.
     *
     * @param sku      product identifier
     * @param quantity units, at least 1
     */
    public record Line(@NotBlank @Size(max = 64) String sku, @Positive int quantity) {
    }
}
