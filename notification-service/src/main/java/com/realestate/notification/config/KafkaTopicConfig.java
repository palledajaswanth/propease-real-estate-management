package com.realestate.notification.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Ensures the enquiry-events and visit-events Kafka topics exist when the broker is available.
 */
@Configuration
public class KafkaTopicConfig {

    @Value("${app.kafka.topics.enquiry-events:enquiry-events}")
    private String enquiryEventsTopic;

    @Value("${app.kafka.topics.visit-events:visit-events}")
    private String visitEventsTopic;

    @Bean
    public NewTopic enquiryEventsTopic() {
        return TopicBuilder.name(enquiryEventsTopic)
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic visitEventsTopic() {
        return TopicBuilder.name(visitEventsTopic)
                .partitions(1)
                .replicas(1)
                .build();
    }
}
