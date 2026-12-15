package dev.incidentcopilot.order.api;

import dev.incidentcopilot.order.order.FailureCode;
import dev.incidentcopilot.order.order.Order;
import dev.incidentcopilot.order.order.OrderStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * An order, as returned by the API.
 *
 * @param id            order id
 * @param customerId    who placed it
 * @param status        CONFIRMED, REJECTED, FAILED or PENDING
 * @param totalCents    amount charged, in cents (0 until stock is reserved)
 * @param reservationId inventory reservation, once stock is reserved
 * @param paymentId     payment, when confirmed
 * @param failureCode   machine-readable reason, when rejected or failed
 * @param failureReason why it was rejected or failed, when it was
 * @param lines         products and quantities
 * @param createdAt     when it was placed
 */
public record OrderResponse(
        UUID id, String customerId, OrderStatus status, long totalCents, UUID reservationId, UUID paymentId,
        FailureCode failureCode, String failureReason, List<PlaceOrderRequest.Line> lines, Instant createdAt) {

    /**
     * @param o entity to convert
     * @return API representation
     */
    public static OrderResponse from(Order o) {
        var lines = o.getLines().stream().map(l -> new PlaceOrderRequest.Line(l.getSku(), l.getQuantity())).toList();
        return new OrderResponse(o.getId(), o.getCustomerId(), o.getStatus(), o.getTotalCents(),
                o.getReservationId(), o.getPaymentId(), o.getFailureCode(), o.getFailureReason(), lines,
                o.getCreatedAt());
    }
}
