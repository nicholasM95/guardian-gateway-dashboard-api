package be.nicholasmeyers.guardiangatewaydashboardapi.log.adapter.stream;

import be.nicholasmeyers.guardiangatewaydashboardapi.log.usecase.CreateLogUseCase;
import be.nicholasmeyers.guardiangatewaydashboardapi.log.usecase.LogCreateRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
public class LogStreamConsumerTest {

    private static final String TOPIC = "access_logs";

    private LogStreamConsumer consumer;

    @Mock
    private CreateLogUseCase createLogUseCase;

    @BeforeEach
    void setUp() {
        consumer = new LogStreamConsumer(createLogUseCase, new ObjectMapper());
    }

    @Test
    void givenMessage_whenOnMessage_thenVerifyCallCreateLogUseCase() {
        // Given
        String json = """
                {
                  "timestamp": "2025-07-28T21:53:33.894196710Z",
                  "method": "POST",
                  "path": "/test",
                  "schema": "https",
                  "port": "443",
                  "client_ip": "1.1.1.1",
                  "status_code": "201",
                  "duration_ms": "4",
                  "user_agent": "Safari",
                  "host": "api.test.be",
                  "request_status": "ALLOWED"
                }
                """;
        ConsumerRecord<String, String> message = new ConsumerRecord<>(TOPIC, 0, 0L, "api.test.be", json);

        // When
        consumer.onMessage(message);

        // Then
        ArgumentCaptor<LogCreateRequest> logCreateRequestArgumentCaptor = ArgumentCaptor.forClass(LogCreateRequest.class);
        verify(createLogUseCase).createLog(logCreateRequestArgumentCaptor.capture());

        LogCreateRequest request = logCreateRequestArgumentCaptor.getValue();
        assertThat(request.timestamp()).isEqualTo("2025-07-28T21:53:33.894196710Z");
        assertThat(request.method()).isEqualTo("POST");
        assertThat(request.path()).isEqualTo("/test");
        assertThat(request.schema()).isEqualTo("https");
        assertThat(request.port()).isEqualTo(443L);
        assertThat(request.clientIp()).isEqualTo("1.1.1.1");
        assertThat(request.statusCode()).isEqualTo("201");
        assertThat(request.durationMs()).isEqualTo(4L);
        assertThat(request.userAgent()).isEqualTo("Safari");
        assertThat(request.host()).isEqualTo("api.test.be");
        assertThat(request.requestStatus()).isEqualTo("ALLOWED");
    }

    @Test
    void givenInvalidJson_whenOnMessage_thenSkipMessage() {
        // Given
        ConsumerRecord<String, String> message = new ConsumerRecord<>(TOPIC, 0, 1L, "api.test.be", "not-json");

        // When
        consumer.onMessage(message);

        // Then
        verify(createLogUseCase, never()).createLog(any());
    }

    @Test
    void givenNonNumericPort_whenOnMessage_thenSkipMessage() {
        // Given
        String json = """
                {
                  "timestamp": "2025-07-28T21:53:33.894196710Z",
                  "method": "POST",
                  "path": "/test",
                  "schema": "https",
                  "port": "abc",
                  "client_ip": "1.1.1.1",
                  "status_code": "201",
                  "duration_ms": "4",
                  "user_agent": "Safari",
                  "host": "api.test.be",
                  "request_status": "ALLOWED"
                }
                """;
        ConsumerRecord<String, String> message = new ConsumerRecord<>(TOPIC, 0, 2L, "api.test.be", json);

        // When
        consumer.onMessage(message);

        // Then
        verify(createLogUseCase, never()).createLog(any());
    }
}
