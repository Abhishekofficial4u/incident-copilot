package dev.incidentcopilot.notify.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.incidentcopilot.notify.consumer.OrderConfirmedEvent;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock NotificationRepository notifications;
    @Mock NotificationSender sender;

    NotificationService service;
    OrderConfirmedEvent event = new OrderConfirmedEvent(UUID.randomUUID(), "OrderConfirmed", 1, Instant.now(),
            UUID.fromString("1234abcd-0000-0000-0000-000000000000"), "c-1", 5998, "USD",
            List.of(new OrderConfirmedEvent.Line("SKU-MOUSE", 2)));

    @BeforeEach
    void setUp() {
        service = new NotificationService(notifications, sender);
    }

    @Test
    void sendsConfirmationWithTotal() {
        when(notifications.save(any())).thenAnswer(inv -> inv.getArgument(0));

        assertThat(service.orderConfirmed(event)).isTrue();

        var sent = ArgumentCaptor.forClass(Notification.class);
        verify(sender).send(sent.capture());
        assertThat(sent.getValue().getSubject()).isEqualTo("Your order 1234abcd is confirmed");
        assertThat(sent.getValue().getBody()).contains("2 item(s)", "USD 59.98");
    }

    @Test
    void duplicateEventIsSkipped() {
        when(notifications.existsByEventId(event.eventId())).thenReturn(true);

        assertThat(service.orderConfirmed(event)).isFalse();
        verify(sender, never()).send(any());
    }
}
