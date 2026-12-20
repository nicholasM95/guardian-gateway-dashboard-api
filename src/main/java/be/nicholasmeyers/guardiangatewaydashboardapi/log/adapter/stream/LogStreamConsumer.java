package be.nicholasmeyers.guardiangatewaydashboardapi.log.adapter.stream;

import be.nicholasmeyers.guardiangatewaydashboardapi.log.usecase.CreateLogUseCase;
import be.nicholasmeyers.guardiangatewaydashboardapi.log.usecase.LogCreateRequest;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.DateTimeException;
import java.util.Map;

@Component
public class LogStreamConsumer {

    private static final Logger log = LoggerFactory.getLogger(LogStreamConsumer.class);

    private static final TypeReference<Map<String, String>> MESSAGE_TYPE = new TypeReference<>() {
    };

    private final CreateLogUseCase createLogUseCase;
    private final ObjectMapper objectMapper;

    public LogStreamConsumer(CreateLogUseCase createLogUseCase, ObjectMapper objectMapper) {
        this.createLogUseCase = createLogUseCase;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "${access-log.topic}")
    public void onMessage(ConsumerRecord<String, String> record) {
        log.info("Received new message from topic '{}' (partition {}, offset {}, key '{}').",
                record.topic(), record.partition(), record.offset(), record.key());

        try {
            Map<String, String> data = objectMapper.readValue(record.value(), MESSAGE_TYPE);
            if (data == null) {
                throw new IllegalArgumentException("Message value is empty");
            }

            String timestamp = data.get("timestamp");
            String method = data.get("method");
            String path = data.get("path");
            String schema = data.get("schema");
            Long port = Long.valueOf(data.get("port"));
            String clientIp = data.get("client_ip");
            String statusCode = data.get("status_code");
            Long durationMs = Long.valueOf(data.get("duration_ms"));
            String userAgent = data.get("user_agent");
            String host = data.get("host");
            String requestStatus = data.get("request_status");

            LogCreateRequest logCreateRequest = new LogCreateRequest(timestamp, method, path, schema, port,
                    clientIp, statusCode, durationMs, userAgent, host, requestStatus);
            createLogUseCase.createLog(logCreateRequest);
        } catch (JsonProcessingException | IllegalArgumentException | DateTimeException e) {
            log.error("Skipping malformed message from topic '{}' (partition {}, offset {}): {}",
                    record.topic(), record.partition(), record.offset(), e.getMessage(), e);
        }
    }
}
