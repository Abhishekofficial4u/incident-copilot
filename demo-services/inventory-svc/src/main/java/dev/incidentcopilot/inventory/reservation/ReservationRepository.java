package dev.incidentcopilot.inventory.reservation;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Database access for {@link Reservation}. */
public interface ReservationRepository extends JpaRepository<Reservation, UUID> {

    /**
     * @param orderId the order id
     * @return the reservation for that order, if one exists
     */
    Optional<Reservation> findByOrderId(String orderId);
}
