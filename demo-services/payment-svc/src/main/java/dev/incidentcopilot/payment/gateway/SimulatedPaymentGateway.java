package dev.incidentcopilot.payment.gateway;

import dev.incidentcopilot.payment.payment.PaymentRequest;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Component;

/**
 * A stand-in for a card network with predictable rules, like a payment provider's test mode.
 *
 * <table>
 *   <caption>Test payment methods</caption>
 *   <tr><th>Token</th><th>Result</th></tr>
 *   <tr><td>{@code tok_visa}, {@code tok_mastercard}, anything else</td><td>approved</td></tr>
 *   <tr><td>{@code tok_decline}</td><td>declined: {@code card_declined}</td></tr>
 *   <tr><td>{@code tok_insufficient_funds}</td><td>declined: {@code insufficient_funds}</td></tr>
 * </table>
 *
 * <p>Any amount above {@code payment.gateway.max-amount-cents} is declined with {@code amount_over_limit}.
 */
@Component
public class SimulatedPaymentGateway implements PaymentGateway {

    private final SimulatedGatewayProperties properties;

    /** @param properties latency and limits */
    public SimulatedPaymentGateway(SimulatedGatewayProperties properties) {
        this.properties = properties;
    }

    @Override
    public GatewayDecision authorize(PaymentRequest request) {
        pause();
        if (request.amountCents() > properties.maxAmountCents()) {
            return GatewayDecision.decline("amount_over_limit");
        }
        return switch (request.paymentMethod()) {
            case "tok_decline" -> GatewayDecision.decline("card_declined");
            case "tok_insufficient_funds" -> GatewayDecision.decline("insufficient_funds");
            default -> GatewayDecision.approve(String.format(Locale.ROOT, "AUTH-%06d",
                    ThreadLocalRandom.current().nextInt(1_000_000)));
        };
    }

    private void pause() {
        long millis = properties.latency().toMillis();
        if (millis <= 0) {
            return;
        }
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
