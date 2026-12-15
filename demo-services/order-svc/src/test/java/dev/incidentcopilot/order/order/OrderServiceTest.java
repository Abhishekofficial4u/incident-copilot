package dev.incidentcopilot.order.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import dev.incidentcopilot.order.inventory.InventoryClient;
import dev.incidentcopilot.order.inventory.InventoryUnavailableException;
import dev.incidentcopilot.order.inventory.StockUnavailableException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock OrderRepository orders;
    @Mock InventoryClient inventory;

    OrderService service;
    List<OrderLine> lines = List.of(new OrderLine("SKU-MOUSE", 1));

    @BeforeEach
    void setUp() {
        service = new OrderService(orders, inventory);
        when(orders.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void confirmsWhenStockIsReserved() {
        UUID reservationId = UUID.randomUUID();
        when(inventory.reserve(anyString(), any())).thenReturn(reservationId);

        Order order = service.placeOrder("c-1", lines);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(order.getReservationId()).isEqualTo(reservationId);
    }

    @Test
    void rejectsWhenStockIsShort() {
        when(inventory.reserve(anyString(), any())).thenThrow(new StockUnavailableException("Not enough stock"));

        Order order = service.placeOrder("c-1", lines);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
        assertThat(order.getFailureReason()).isEqualTo("Not enough stock");
    }

    @Test
    void failsWhenInventoryIsDown() {
        when(inventory.reserve(anyString(), any()))
                .thenThrow(new InventoryUnavailableException("timeout", null));

        Order order = service.placeOrder("c-1", lines);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.FAILED);
    }
}
