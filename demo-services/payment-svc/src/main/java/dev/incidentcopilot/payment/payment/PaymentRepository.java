package dev.incidentcopilot.payment.payment;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Database access for {@link Payment}. */
public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    /**
     * @param orderId order id
     * @return the payment for that order, if one exists
     */
    Optional<Payment> findByOrderId(String orderId);
}
