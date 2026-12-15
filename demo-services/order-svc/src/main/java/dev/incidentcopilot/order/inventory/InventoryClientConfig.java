package dev.incidentcopilot.order.inventory;

import java.net.http.HttpClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Builds the HTTP client used to call inventory-svc, with explicit timeouts. */
@Configuration
public class InventoryClientConfig {

    /**
     * Uses Spring's auto-configured builder so metrics and (later) tracing are attached.
     *
     * @param builder    Spring's RestClient builder
     * @param properties base URL and timeouts
     * @return client pointed at inventory-svc
     */
    @Bean
    RestClient inventoryRestClient(RestClient.Builder builder, InventoryClientProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(properties.connectTimeout()).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(properties.readTimeout());
        return builder.baseUrl(properties.baseUrl().toString()).requestFactory(factory).build();
    }
}
