package dev.incidentcopilot.notify.consumer;

import com.fasterxml.jackson.core.JsonProcessingException;
import org.apache.kafka.common.TopicPartition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * What happens when a message cannot be processed: retry twice, one second apart, then
 * publish it to {@code <topic>.DLT} (same partition) so one bad message never blocks the
 * partition. Messages that can never succeed (bad JSON, missing fields) skip the retries.
 * Exception details travel in the dead-lettered record's {@code kafka_dlt-*} headers.
 */
@Configuration
public class KafkaErrorHandlingConfig {

    private static final Logger log = LoggerFactory.getLogger(KafkaErrorHandlingConfig.class);

    /** Suffix added to a topic name to get its dead-letter topic. */
    public static final String DLT_SUFFIX = ".DLT";

    /**
     * @param template producer used to write to the dead-letter topic
     * @return the listener error handler Spring Boot attaches to every listener
     */
    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<Object, Object> template) {
        var deadLetter = new DeadLetterPublishingRecoverer(template,
                (record, e) -> new TopicPartition(record.topic() + DLT_SUFFIX, record.partition()));
        var handler = new DefaultErrorHandler((record, e) -> {
            log.warn("Sending {}-{}@{} to {}{}: {}", record.topic(), record.partition(), record.offset(),
                    record.topic(), DLT_SUFFIX, rootMessage(e));
            deadLetter.accept(record, e);
        }, new FixedBackOff(1000L, 2));
        handler.addNotRetryableExceptions(JsonProcessingException.class, IllegalArgumentException.class);
        return handler;
    }

    private static String rootMessage(Throwable e) {
        Throwable t = e;
        while (t.getCause() != null && t.getCause() != t) {
            t = t.getCause();
        }
        return t.getClass().getSimpleName() + ": " + t.getMessage();
    }
}
