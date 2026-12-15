package dev.incidentcopilot.order.events;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/** Declares the topics order-svc owns; Spring creates them on startup if missing. */
@Configuration
public class KafkaTopicsConfig {

    /**
     * @param topic topic name
     * @return {@code orders.events} with 3 partitions (keyed by order id)
     */
    @Bean
    NewTopic ordersEventsTopic(@Value("${orders.events-topic:orders.events}") String topic) {
        return TopicBuilder.name(topic).partitions(3).replicas(1).build();
    }
}
