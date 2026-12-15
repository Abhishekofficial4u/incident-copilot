package dev.incidentcopilot.payment.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.incidentcopilot.payment.gateway.GatewayDecision;
import dev.incidentcopilot.payment.gateway.PaymentGateway;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock PaymentRepository payments;
    @Mock PaymentGateway gateway;

    PaymentService service;
    PaymentRequest request = new PaymentRequest("o-1", "c-1", 5998, "USD", "tok_visa");

    @BeforeEach
    void setUp() {
        service = new PaymentService(payments, gateway);
    }

    @Test
    void approvedChargeIsStoredAsAuthorized() {
        when(payments.findByOrderId("o-1")).thenReturn(Optional.empty());
        when(gateway.authorize(request)).thenReturn(GatewayDecision.approve("AUTH-000001"));
        when(payments.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Payment p = service.authorize(request);

        assertThat(p.getStatus()).isEqualTo(PaymentStatus.AUTHORIZED);
        assertThat(p.getAuthCode()).isEqualTo("AUTH-000001");
        assertThat(p.getAmountCents()).isEqualTo(5998);
    }

    @Test
    void declinedChargeIsStoredWithReason() {
        when(payments.findByOrderId("o-1")).thenReturn(Optional.empty());
        when(gateway.authorize(request)).thenReturn(GatewayDecision.decline("card_declined"));
        when(payments.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Payment p = service.authorize(request);

        assertThat(p.getStatus()).isEqualTo(PaymentStatus.DECLINED);
        assertThat(p.getDeclineReason()).isEqualTo("card_declined");
    }

    @Test
    void retryForSameOrderNeverChargesAgain() {
        Payment existing = Payment.authorized(request, "AUTH-000001");
        when(payments.findByOrderId("o-1")).thenReturn(Optional.of(existing));

        Payment p = service.authorize(request);

        assertThat(p).isSameAs(existing);
        verify(gateway, never()).authorize(any());
    }
}
