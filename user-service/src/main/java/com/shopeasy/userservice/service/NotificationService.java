package com.shopeasy.userservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * user-service does NOT send emails itself. It puts a message on the Kafka topic "notifications";
 * the future notification-service will read it and send the real email/SMS.
 * In development, app.notifications.log-codes=true also prints the code in the console so you can test.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final KafkaTemplate<String, String> kafkaTemplate;

    @Value("${app.notifications.topic:notifications}")
    private String topic;

    @Value("${app.notifications.log-codes:false}")
    private boolean logCodes;

    public void sendCode(String type, String email, String code, String subject, String body) {
        if (logCodes) {
            log.info("DEV ONLY - {} code for {}: {}", type, email, code);   // never enable in production
        }
        String json = "{\"type\":\"" + type + "\",\"to\":\"" + clean(email) + "\",\"subject\":\"" + clean(subject)
                + "\",\"body\":\"" + clean(body) + "\",\"occurredAt\":\"" + Instant.now() + "\"}";
        try {
            kafkaTemplate.send(topic, email, json).whenComplete((r, ex) -> {
                if (ex != null) log.warn("Notification not queued type={}: {}", type, ex.getMessage());
            });
        } catch (Exception ex) {
            log.warn("Kafka unavailable, notification {} not queued: {}", type, ex.getMessage());
        }
    }

    private static String clean(String s) { return s == null ? "" : s.replace("\"", "").replace("\\", ""); }
}
