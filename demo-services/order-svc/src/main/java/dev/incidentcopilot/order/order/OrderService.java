package dev.incidentcopilot.order.order;

import dev.incidentcopilot.order.events.OrderEventPublisher;
import dev.incidentcopilot.order.inventory.InventoryClient;
import dev.incidentcopilot.order.inventory.InventoryUnavailableException;
import dev.incidentcopilot.order.inventory.Reservation;
import dev.incidentcopilot.order.inventory.StockUnavailableException;
import dev.incidentcopilot.order.payment.PaymentClient;
import dev.incidentcopilot.order.payment.PaymentDeclinedException;
import dev.incidentcopilot.order.payment.PaymentUnavailableException;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Places orders: save, reserve stock, charge payment, confirm, publish an event.
 *
 * <pre>
 * PENDING ──reserve──▶ (stock short)        ──▶ REJECTED
 *         │            (inventory down)     ──▶ FAILED
 *         └─▶ reserved ──charge──▶ (declined)    ──release──▶ REJECTED
 *                       │          (payment down) ──release──▶ FAILED
 *                       └─▶ CONFIRMED ──▶ OrderConfirmed event to Kafka
 * </pre>
 *
 * <p>Remote calls happen outside database transactions (ADR-007). When payment does not
 * succeed, the stock reservation is released so it is not held forever.
 */
@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orders;
    private final InventoryClient inventory;
    private final PaymentClient payments;
    private final OrderEventPublisher events;

    /**
     * @param orders    order repository
     * @param inventory client for inventory-svc
     * @param payments  client for payment-svc
     * @param events    Kafka event publisher
     */
    public OrderService(OrderRepository orders, InventoryClient inventory, PaymentClient payments,
            OrderEventPublisher events) {
        this.orders = orders;
        this.inventory = inventory;
        this.payments = payments;
        this.events = events;
    }

    /**
     * Saves an order, reserves its stock and charges it.
     *
     * @param customerId    who is ordering
     * @param lines         products and quantities
     * @param paymentMethod payment token, for example {@code tok_visa}
     * @return the order in its final status: CONFIRMED, REJECTED or FAILED
     */
    public Order placeOrder(String customerId, List<OrderLine> lines, String paymentMethod) {
        Order order = orders.save(new Order(customerId, lines, paymentMethod));
        log.info("Order {} received for customer {} with {} lines", order.getId(), customerId, lines.size());

        Reservation reservation;
        try {
            reservation = inventory.reserve(order.getId().toString(), lines);
        } catch (StockUnavailableException e) {
            order.reject(FailureCode.OUT_OF_STOCK, e.getMessage());
            log.warn("Order {} rejected: {}", order.getId(), e.getMessage());
            return orders.save(order);
        } catch (InventoryUnavailableException e) {
            order.fail(FailureCode.INVENTORY_UNAVAILABLE, e.getMessage());
            log.error("Order {} failed: inventory-svc unavailable", order.getId(), e);
            return orders.save(order);
        }
        order.reserved(reservation.id(), reservation.totalCents());
        order = orders.save(order);

        try {
            UUID paymentId = payments.charge(order.getId().toString(), customerId, reservation.totalCents(),
                    paymentMethod);
            order.confirm(paymentId);
            log.info("Order {} confirmed: reservation {}, payment {}, total {} cents",
                    order.getId(), reservation.id(), paymentId, reservation.totalCents());
        } catch (PaymentDeclinedException e) {
            releaseQuietly(order);
            order.reject(FailureCode.PAYMENT_DECLINED, e.getMessage());
            log.warn("Order {} rejected: {}", order.getId(), e.getMessage());
        } catch (PaymentUnavailableException e) {
            releaseQuietly(order);
            order.fail(FailureCode.PAYMENT_UNAVAILABLE, e.getMessage());
            log.error("Order {} failed: payment-svc unavailable", order.getId(), e);
        }

        Order saved = orders.save(order);
        if (saved.getStatus() == OrderStatus.CONFIRMED) {
            events.orderConfirmed(saved);
        }
        return saved;
    }

    /** Releasing is best effort: if it fails the stock stays reserved and is logged for follow-up. */
    private void releaseQuietly(Order order) {
        try {
            inventory.release(order.getReservationId());
            log.info("Released reservation {} for order {}", order.getReservationId(), order.getId());
        } catch (RuntimeException e) {
            log.error("Could not release reservation {} for order {}; stock stays held",
                    order.getReservationId(), order.getId(), e);
        }
    }

    /**
     * @param id order id
     * @return the order
     * @throws OrderNotFoundException if the id does not exist
     */
    @Transactional(readOnly = true)
    public Order get(UUID id) {
        return orders.findById(id).orElseThrow(() -> new OrderNotFoundException(id));
    }

    /**
     * @param customerId customer id
     * @return that customer's orders, newest first
     */
    @Transactional(readOnly = true)
    public List<Order> forCustomer(String customerId) {
        return orders.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }
}
