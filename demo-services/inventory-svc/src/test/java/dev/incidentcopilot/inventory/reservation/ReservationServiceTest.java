package dev.incidentcopilot.inventory.reservation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.incidentcopilot.inventory.item.InsufficientStockException;
import dev.incidentcopilot.inventory.item.InventoryItem;
import dev.incidentcopilot.inventory.item.InventoryItemRepository;
import dev.incidentcopilot.inventory.item.ItemNotFoundException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    @Mock InventoryItemRepository items;
    @Mock ReservationRepository reservations;

    ReservationService service;
    InventoryItem keyboard;

    @BeforeEach
    void setUp() {
        service = new ReservationService(items, reservations);
        keyboard = new InventoryItem("SKU-KEYBOARD", "Keyboard", 10, 7999);
    }

    @Test
    void reserveMovesUnitsFromAvailableToReserved() {
        when(reservations.findByOrderId("o-1")).thenReturn(Optional.empty());
        when(items.findBySkuForUpdate("SKU-KEYBOARD")).thenReturn(Optional.of(keyboard));
        when(reservations.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Reservation r = service.reserve("o-1", List.of(new ReservationLine("SKU-KEYBOARD", 3)));

        assertThat(r.getStatus()).isEqualTo(ReservationStatus.ACTIVE);
        assertThat(keyboard.getAvailable()).isEqualTo(7);
        assertThat(keyboard.getReserved()).isEqualTo(3);
        assertThat(r.getTotalCents()).isEqualTo(3 * 7999);
        assertThat(r.getLines().get(0).getUnitPriceCents()).isEqualTo(7999);
    }

    @Test
    void reserveIsIdempotentPerOrderId() {
        var existing = new Reservation("o-1", List.of(new ReservationLine("SKU-KEYBOARD", 3)));
        when(reservations.findByOrderId("o-1")).thenReturn(Optional.of(existing));

        Reservation r = service.reserve("o-1", List.of(new ReservationLine("SKU-KEYBOARD", 3)));

        assertThat(r).isSameAs(existing);
        verify(items, never()).findBySkuForUpdate(any());
        verify(reservations, never()).save(any());
    }

    @Test
    void reserveFailsWhenStockIsShort() {
        when(reservations.findByOrderId("o-2")).thenReturn(Optional.empty());
        when(items.findBySkuForUpdate("SKU-KEYBOARD")).thenReturn(Optional.of(keyboard));

        assertThatThrownBy(() -> service.reserve("o-2", List.of(new ReservationLine("SKU-KEYBOARD", 11))))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("requested 11, available 10");
        verify(reservations, never()).save(any());
    }

    @Test
    void reserveFailsForUnknownSku() {
        when(reservations.findByOrderId("o-3")).thenReturn(Optional.empty());
        when(items.findBySkuForUpdate("SKU-NOPE")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.reserve("o-3", List.of(new ReservationLine("SKU-NOPE", 1))))
                .isInstanceOf(ItemNotFoundException.class);
    }

    @Test
    void releaseReturnsStockAndIsIdempotent() {
        keyboard.reserve(4);
        var reservation = new Reservation("o-4", List.of(new ReservationLine("SKU-KEYBOARD", 4)));
        when(reservations.findById(reservation.getId())).thenReturn(Optional.of(reservation));
        when(items.findBySkuForUpdate("SKU-KEYBOARD")).thenReturn(Optional.of(keyboard));

        service.release(reservation.getId());
        service.release(reservation.getId());

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.RELEASED);
        assertThat(keyboard.getAvailable()).isEqualTo(10);
        assertThat(keyboard.getReserved()).isZero();
    }
}
