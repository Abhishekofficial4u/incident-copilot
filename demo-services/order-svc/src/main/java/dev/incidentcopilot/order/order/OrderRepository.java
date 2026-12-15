package dev.incidentcopilot.order.order;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Database access for {@link Order}. */
public interface OrderRepository extends JpaRepository<Order, UUID> {

    /**
     * @param customerId customer id
     * @return that customer's orders, newest first
     */
    List<Order> findByCustomerIdOrderByCreatedAtDesc(String customerId);
}
