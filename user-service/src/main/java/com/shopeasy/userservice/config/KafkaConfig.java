package com.shopeasy.userservice.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    // Spring's KafkaAdmin creates this topic on startup if it doesn't exist
    @Bean
    public NewTopic userEventsTopic(@Value("${app.kafka.topic}") String topic) {
        return TopicBuilder.name(topic).partitions(1).replicas(1).build();
    }

    // Messages for the future notification-service (verification and password-reset emails)
    @Bean
    public NewTopic notificationsTopic(@Value("${app.notifications.topic:notifications}") String topic) {
        return TopicBuilder.name(topic).partitions(1).replicas(1).build();
    }
}
