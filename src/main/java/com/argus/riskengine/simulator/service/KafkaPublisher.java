package com.argus.riskengine.simulator.service;

import com.argus.riskengine.common.exception.BadRequestException;
import com.argus.riskengine.simulator.model.TransactionEvent;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
public class KafkaPublisher {
    private final KafkaTemplate<String, TransactionEvent> kafkaTemplate;
    private final String kafkaTopic;

    public KafkaPublisher(@Qualifier("normalEventTemplate") KafkaTemplate<String, TransactionEvent> kafkaTemplate, @Value("${argus.kafka.topic}") String kafkaTopic) {
        this.kafkaTemplate = kafkaTemplate;
        this.kafkaTopic = kafkaTopic;
    }

    public CompletableFuture<SendResult<String, TransactionEvent>> publishEvent(TransactionEvent event) {
        if (event == null) {
            throw new BadRequestException("Invalid Event");
        }
        return kafkaTemplate.send(kafkaTopic, event.transactionId(), event);
    }
}
