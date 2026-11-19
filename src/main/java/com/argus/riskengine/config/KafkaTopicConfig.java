package com.argus.riskengine.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {
    private final String topicName;

    public KafkaTopicConfig(@Value("${argus.kafka.topic}") String topicName) {
        this.topicName = topicName;
    }

    @Bean
    public NewTopic mainTopic() {
        return TopicBuilder.name(topicName)
                           .partitions(3)
                           .replicas(1)
                           .build();
    }

    @Bean
    public NewTopic dltTopic() {
        return TopicBuilder.name(topicName + ".DLT")
                           .partitions(3)
                           .replicas(1)
                           .build();
    }
}
