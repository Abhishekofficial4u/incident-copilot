package dev.incidentcopilot.order.api;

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
 * @param reservationId inventory reservation, when confirmed
 * @param failureReason why it was rejected or failed, when it was
 * @param lines         products and quantities
 * @param createdAt     when it was placed
 */
public record OrderResponse(
        UUID id, String customerId, OrderStatus status, UUID reservationId, String failureReason,
        List<PlaceOrderRequest.Line> lines, Instant createdAt) {

    /**
     * @param o entity to convert
     * @return API representation
     */
    public static OrderResponse from(Order o) {
        var lines = o.getLines().stream().map(l -> new PlaceOrderRequest.Line(l.getSku(), l.getQuantity())).toList();
        return new OrderResponse(o.getId(), o.getCustomerId(), o.getStatus(), o.getReservationId(),
                o.getFailureReason(), lines, o.getCreatedAt());
    }
}
