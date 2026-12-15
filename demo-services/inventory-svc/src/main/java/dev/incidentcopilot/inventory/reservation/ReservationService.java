package dev.incidentcopilot.inventory.reservation;

import dev.incidentcopilot.inventory.item.InventoryItem;
import dev.incidentcopilot.inventory.item.InventoryItemRepository;
import dev.incidentcopilot.inventory.item.ItemNotFoundException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reserves and releases stock. All-or-nothing: if any line cannot be reserved, the whole
 * transaction rolls back and no stock changes.
 */
@Service
public class ReservationService {

    private static final Logger log = LoggerFactory.getLogger(ReservationService.class);

    private final InventoryItemRepository items;
    private final ReservationRepository reservations;

    /**
     * @param items        stock repository
     * @param reservations reservation repository
     */
    public ReservationService(InventoryItemRepository items, ReservationRepository reservations) {
        this.items = items;
        this.reservations = reservations;
    }

    /**
     * Reserves stock for an order. Calling it again with the same order id returns the
     * existing reservation instead of reserving twice (safe for client retries).
     *
     * @param orderId the order to reserve for
     * @param lines   products and quantities; must not be empty
     * @return the active reservation
     * @throws ItemNotFoundException if a SKU does not exist
     * @throws dev.incidentcopilot.inventory.item.InsufficientStockException if any line is short
     */
    @Transactional
    public Reservation reserve(String orderId, List<ReservationLine> lines) {
        var existing = reservations.findByOrderId(orderId);
        if (existing.isPresent()) {
            log.info("Reservation already exists for order {}, returning it", orderId);
            return existing.get();
        }

        // Lock rows in a fixed order (by SKU) so two orders with the same products
        // cannot deadlock each other. Each line records the price at this moment.
        List<ReservationLine> priced = new ArrayList<>();
        lines.stream()
                .sorted(Comparator.comparing(ReservationLine::getSku))
                .forEach(line -> {
                    InventoryItem item = items.findBySkuForUpdate(line.getSku())
                            .orElseThrow(() -> new ItemNotFoundException(line.getSku()));
                    item.reserve(line.getQuantity());
                    priced.add(new ReservationLine(line.getSku(), line.getQuantity(), item.getPriceCents()));
                });

        Reservation saved = reservations.save(new Reservation(orderId, priced));
        log.info("Reserved stock for order {} as reservation {}", orderId, saved.getId());
        return saved;
    }

    /**
     * Returns a reservation's stock to available. Releasing twice is a no-op.
     *
     * @param id reservation id
     * @return the released reservation
     * @throws ReservationNotFoundException if the id does not exist
     */
    @Transactional
    public Reservation release(UUID id) {
        Reservation reservation = get(id);
        if (reservation.getStatus() == ReservationStatus.RELEASED) {
            return reservation;
        }
        for (ReservationLine line : reservation.getLines()) {
            items.findBySkuForUpdate(line.getSku()).ifPresent(item -> item.release(line.getQuantity()));
        }
        reservation.markReleased();
        log.info("Released reservation {} for order {}", id, reservation.getOrderId());
        return reservation;
    }

    /**
     * @param id reservation id
     * @return the reservation
     * @throws ReservationNotFoundException if the id does not exist
     */
    @Transactional(readOnly = true)
    public Reservation get(UUID id) {
        return reservations.findById(id).orElseThrow(() -> new ReservationNotFoundException(id));
    }
}
