package dev.incidentcopilot.payment.gateway;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Behaviour of the simulated card gateway ({@code payment.gateway.*}).
 *
 * @param latency        delay added to every authorization, like a real network call;
 *                       raising it is how a slow payment provider is simulated (chaos)
 * @param maxAmountCents charges above this are declined with {@code amount_over_limit}
 */
@ConfigurationProperties("payment.gateway")
public record SimulatedGatewayProperties(
        @DefaultValue("50ms") Duration latency,
        @DefaultValue("500000") long maxAmountCents) {
}
