package dev.incidentcopilot.order.payment;

import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Settings for calling payment-svc ({@code payment.client.*}).
 *
 * @param baseUrl        where payment-svc runs
 * @param connectTimeout how long to wait to open a connection
 * @param readTimeout    how long to wait for an answer; payment gateways are slower than
 *                       internal services, so this is longer than inventory's
 * @param currency       ISO 4217 currency for all orders (single-currency demo shop)
 */
@ConfigurationProperties("payment.client")
public record PaymentClientProperties(
        @DefaultValue("http://localhost:8083") URI baseUrl,
        @DefaultValue("1s") Duration connectTimeout,
        @DefaultValue("3s") Duration readTimeout,
        @DefaultValue("USD") String currency) {
}
