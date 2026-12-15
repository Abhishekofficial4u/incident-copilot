package dev.incidentcopilot.order.inventory;

import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Settings for calling inventory-svc ({@code inventory.client.*} in application.yml).
 *
 * @param baseUrl        where inventory-svc runs
 * @param connectTimeout how long to wait to open a connection
 * @param readTimeout    how long to wait for a response; keep it short so a slow
 *                       inventory-svc fails orders fast instead of piling up threads
 */
@ConfigurationProperties("inventory.client")
public record InventoryClientProperties(
        @DefaultValue("http://localhost:8082") URI baseUrl,
        @DefaultValue("1s") Duration connectTimeout,
        @DefaultValue("2s") Duration readTimeout) {
}
