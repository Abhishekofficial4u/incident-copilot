package dev.incidentcopilot.order.payment;

import java.net.http.HttpClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Builds the HTTP client used to call payment-svc, with explicit timeouts. */
@Configuration
public class PaymentClientConfig {

    /**
     * @param builder    Spring's RestClient builder (adds metrics)
     * @param properties base URL and timeouts
     * @return client pointed at payment-svc
     */
    @Bean
    RestClient paymentRestClient(RestClient.Builder builder, PaymentClientProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(properties.connectTimeout()).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(properties.readTimeout());
        return builder.clone().baseUrl(properties.baseUrl().toString()).requestFactory(factory).build();
    }
}
