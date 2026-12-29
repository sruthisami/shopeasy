package com.shopeasy.userservice.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
import java.util.Properties;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;

/**
 * Checks that user actions publish events to the REAL Kafka topic "user-events".
 * The test opens its own small consumer (like kafka-console-consumer) before the action,
 * then waits up to 10 seconds for the matching message.
 */
class KafkaEventIT extends IntegrationTestBase {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;     // same Kafka address the app uses (localhost:9094)

    @Value("${app.kafka.topic}")
    private String topic;                // "user-events"

    @Test
    void register_publishesUserRegisteredEvent() throws Exception {
        String email = uniqueEmail();
        try (KafkaConsumer<String, String> consumer = consumerAtEndOfTopic()) {
            register(email, PASSWORD);

            assertThat(waitForEvent(consumer, "USER_REGISTERED", email))
                    .as("USER_REGISTERED event for " + email).isTrue();
        }
    }

    @Test
    void login_publishesUserLoggedInEvent() throws Exception {
        String email = uniqueEmail();
        register(email, PASSWORD);
        try (KafkaConsumer<String, String> consumer = consumerAtEndOfTopic()) {
            loginAndGetToken(email, PASSWORD);

            assertThat(waitForEvent(consumer, "USER_LOGGED_IN", email))
                    .as("USER_LOGGED_IN event for " + email).isTrue();
        }
    }

    /** A consumer that starts reading from the END of the topic, so it only sees new messages. */
    private KafkaConsumer<String, String> consumerAtEndOfTopic() {
        Properties props = new Properties();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, "false");    // test only reads, never commits

        KafkaConsumer<String, String> consumer = new KafkaConsumer<>(props);
        List<TopicPartition> partitions = consumer.partitionsFor(topic).stream()
                .map(p -> new TopicPartition(topic, p.partition()))
                .toList();
        consumer.assign(partitions);
        consumer.seekToEnd(partitions);
        partitions.forEach(consumer::position);                          // make the "end" position fixed now
        return consumer;
    }

    /** Polls for up to 10 seconds for a message with this event type and email. */
    private boolean waitForEvent(KafkaConsumer<String, String> consumer, String type, String email) {
        long deadline = System.currentTimeMillis() + 10_000;
        while (System.currentTimeMillis() < deadline) {
            for (ConsumerRecord<String, String> record : consumer.poll(Duration.ofMillis(500))) {
                String json = record.value();
                if (json.contains("\"type\":\"" + type + "\"") && json.contains(email)) {
                    return true;
                }
            }
        }
        return false;
    }
}
