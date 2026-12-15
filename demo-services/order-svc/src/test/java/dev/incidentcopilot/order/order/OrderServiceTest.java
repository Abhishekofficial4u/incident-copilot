package dev.incidentcopilot.order.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock OrderRepository orders;
    @Mock InventoryClient inventory;
    @Mock PaymentClient payments;
    @Mock OrderEventPublisher events;

    OrderService service;
    List<OrderLine> lines = List.of(new OrderLine("SKU-MOUSE", 2));
    Reservation reservation = new Reservation(UUID.randomUUID(), 5998);

    @BeforeEach
    void setUp() {
        service = new OrderService(orders, inventory, payments, events);
        when(orders.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void confirmsAndPublishesWhenStockAndPaymentSucceed() {
        UUID paymentId = UUID.randomUUID();
        when(inventory.reserve(anyString(), any())).thenReturn(reservation);
        when(payments.charge(anyString(), eq("c-1"), eq(5998L), eq("tok_visa"))).thenReturn(paymentId);

        Order order = service.placeOrder("c-1", lines, "tok_visa");

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(order.getTotalCents()).isEqualTo(5998);
        assertThat(order.getPaymentId()).isEqualTo(paymentId);
        verify(events).orderConfirmed(order);
    }

    @Test
    void rejectsWithoutChargingWhenStockIsShort() {
        when(inventory.reserve(anyString(), any())).thenThrow(new StockUnavailableException("Not enough stock"));

        Order order = service.placeOrder("c-1", lines, "tok_visa");

        assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
        assertThat(order.getFailureCode()).isEqualTo(FailureCode.OUT_OF_STOCK);
        verify(payments, never()).charge(anyString(), anyString(), anyLong(), anyString());
        verify(events, never()).orderConfirmed(any());
    }

    @Test
    void failsWhenInventoryIsDown() {
        when(inventory.reserve(anyString(), any())).thenThrow(new InventoryUnavailableException("timeout", null));

        Order order = service.placeOrder("c-1", lines, "tok_visa");

        assertThat(order.getStatus()).isEqualTo(OrderStatus.FAILED);
        assertThat(order.getFailureCode()).isEqualTo(FailureCode.INVENTORY_UNAVAILABLE);
    }

    @Test
    void declinedPaymentRejectsAndReleasesStock() {
        when(inventory.reserve(anyString(), any())).thenReturn(reservation);
        when(payments.charge(anyString(), anyString(), anyLong(), anyString()))
                .thenThrow(new PaymentDeclinedException("card_declined"));

        Order order = service.placeOrder("c-1", lines, "tok_decline");

        assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
        assertThat(order.getFailureCode()).isEqualTo(FailureCode.PAYMENT_DECLINED);
        verify(inventory).release(reservation.id());
        verify(events, never()).orderConfirmed(any());
    }

    @Test
    void paymentOutageFailsAndReleasesStockEvenIfReleaseFails() {
        when(inventory.reserve(anyString(), any())).thenReturn(reservation);
        when(payments.charge(anyString(), anyString(), anyLong(), anyString()))
                .thenThrow(new PaymentUnavailableException("timeout", null));
        org.mockito.Mockito.doThrow(new InventoryUnavailableException("down", null))
                .when(inventory).release(reservation.id());

        Order order = service.placeOrder("c-1", lines, "tok_visa");

        assertThat(order.getStatus()).isEqualTo(OrderStatus.FAILED);
        assertThat(order.getFailureCode()).isEqualTo(FailureCode.PAYMENT_UNAVAILABLE);
    }
}
