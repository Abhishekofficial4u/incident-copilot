package dev.incidentcopilot.order.order;

import dev.incidentcopilot.order.inventory.InventoryClient;
import dev.incidentcopilot.order.inventory.InventoryUnavailableException;
import dev.incidentcopilot.order.inventory.StockUnavailableException;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Places orders. The order is saved first, then stock is reserved over HTTP, then the
 * final status is saved.
 *
 * <p>The HTTP call is deliberately outside any database transaction: holding a database
 * connection while waiting on another service is a classic cause of connection-pool
 * exhaustion (chaos scenario 4).
 */
@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orders;
    private final InventoryClient inventory;

    /**
     * @param orders    order repository
     * @param inventory client for inventory-svc
     */
    public OrderService(OrderRepository orders, InventoryClient inventory) {
        this.orders = orders;
        this.inventory = inventory;
    }

    /**
     * Saves an order and tries to reserve its stock.
     *
     * @param customerId who is ordering
     * @param lines      products and quantities
     * @return the order in its final status: CONFIRMED, REJECTED or FAILED
     */
    public Order placeOrder(String customerId, List<OrderLine> lines) {
        Order order = orders.save(new Order(customerId, lines));
        log.info("Order {} received for customer {} with {} lines", order.getId(), customerId, lines.size());

        try {
            UUID reservationId = inventory.reserve(order.getId().toString(), lines);
            order.confirm(reservationId);
            log.info("Order {} confirmed with reservation {}", order.getId(), reservationId);
        } catch (StockUnavailableException e) {
            order.reject(e.getMessage());
            log.warn("Order {} rejected: {}", order.getId(), e.getMessage());
        } catch (InventoryUnavailableException e) {
            order.fail(e.getMessage());
            log.error("Order {} failed: inventory-svc unavailable", order.getId(), e);
        }
        return orders.save(order);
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
