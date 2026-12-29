package com.shopeasy.userservice.event;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Audit consumer: reads every user event back from Kafka and logs it.
 * In the full system a notification-service would do this (e.g. send a welcome email).
 */
@Component
@Slf4j
public class UserEventListener {

    @KafkaListener(topics = "${app.kafka.topic}", groupId = "user-audit")
    public void onUserEvent(ConsumerRecord<String, String> record) {
        log.info("AUDIT user-event key={} partition={} offset={} value={}",
                record.key(), record.partition(), record.offset(), record.value());
    }
}
