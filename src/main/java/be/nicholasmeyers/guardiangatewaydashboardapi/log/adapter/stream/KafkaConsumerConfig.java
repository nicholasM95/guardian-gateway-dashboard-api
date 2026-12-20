package be.nicholasmeyers.guardiangatewaydashboardapi.log.adapter.stream;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConsumerConfig {

    /**
     * Malformed messages are already logged and skipped in {@link LogStreamConsumer}.
     * Any other failure (e.g. a transient database error) is retried twice, after which
     * the record is logged (with topic/partition/offset) and skipped so consumption continues.
     */
    @Bean
    public DefaultErrorHandler kafkaErrorHandler() {
        return new DefaultErrorHandler(new FixedBackOff(1000L, 2L));
    }
}
