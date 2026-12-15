package dev.incidentcopilot.payment.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import dev.incidentcopilot.payment.payment.PaymentRequest;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SimulatedPaymentGatewayTest {

    SimulatedPaymentGateway gateway =
            new SimulatedPaymentGateway(new SimulatedGatewayProperties(Duration.ZERO, 500_000));

    @ParameterizedTest
    @CsvSource({"tok_decline,card_declined", "tok_insufficient_funds,insufficient_funds"})
    void testTokensDecline(String token, String reason) {
        GatewayDecision d = gateway.authorize(new PaymentRequest("o", "c", 100, "USD", token));
        assertThat(d.approved()).isFalse();
        assertThat(d.declineReason()).isEqualTo(reason);
    }

    @Test
    void normalTokenIsApprovedWithAuthCode() {
        GatewayDecision d = gateway.authorize(new PaymentRequest("o", "c", 100, "USD", "tok_visa"));
        assertThat(d.approved()).isTrue();
        assertThat(d.authCode()).matches("AUTH-\\d{6}");
    }

    @Test
    void amountOverLimitIsDeclined() {
        GatewayDecision d = gateway.authorize(new PaymentRequest("o", "c", 500_001, "USD", "tok_visa"));
        assertThat(d.declineReason()).isEqualTo("amount_over_limit");
    }
}
