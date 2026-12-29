package com.shopeasy.userservice.event;

import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Publishes user events (USER_REGISTERED, USER_LOGGED_IN, USER_UPDATED, PASSWORD_CHANGED, USER_DELETED)
 * to Kafka as JSON. Other services (orders, notifications) can react without calling us.
 * If Kafka is down, the user action still succeeds and the failure is logged.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class UserEventPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final MeterRegistry meterRegistry;

    @Value("${app.kafka.topic}")
    private String topic;

    public void publish(String type, Long userId, String email) {
        String json = "{\"type\":\"" + type + "\",\"userId\":" + userId
                + ",\"email\":\"" + email.replace("\"", "") + "\",\"occurredAt\":\"" + Instant.now() + "\"}";
        meterRegistry.counter("shopeasy.user.events", "type", type).increment();   // Grafana panel
        try {
            kafkaTemplate.send(topic, String.valueOf(userId), json)        // key = userId keeps one user's events in order
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.warn("Kafka publish failed type={} userId={}: {}", type, userId, ex.getMessage());
                        } else {
                            log.info("Published {} userId={} offset={}", type, userId,
                                    result.getRecordMetadata().offset());
                        }
                    });
        } catch (Exception ex) {
            log.warn("Kafka unavailable, event {} for userId={} not sent: {}", type, userId, ex.getMessage());
        }
    }
}
