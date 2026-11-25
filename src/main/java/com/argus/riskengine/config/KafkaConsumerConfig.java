package com.argus.riskengine.config;

import com.argus.riskengine.simulator.model.TransactionEvent;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.Serializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.DelegatingByTypeSerializer;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;
import org.springframework.util.backoff.ExponentialBackOff;

import java.util.Map;


@Configuration
public class KafkaConsumerConfig {
    private final String topicName;

    public KafkaConsumerConfig(@Value("${argus.kafka.topic}") String topicName) {
        this.topicName = topicName;
    }

    @Bean
    public DeadLetterPublishingRecoverer deadLetterPublishingRecoverer(@Qualifier("dltKafkaTemplate") KafkaTemplate<String, Object> payload) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(payload, ((consumerRecord, exception) -> new TopicPartition(topicName + ".DLT", consumerRecord.partition())));
        recoverer.setFailIfSendResultIsError(true);
        return recoverer;
    }

    @Bean
    public ExponentialBackOff backOff() {
        ExponentialBackOff exponentialBackOff = new ExponentialBackOff();
        exponentialBackOff.setInitialInterval(1000L);
        exponentialBackOff.setMultiplier(2.0);
        exponentialBackOff.setMaxAttempts(3);
        exponentialBackOff.setMaxInterval(4000L);
        return exponentialBackOff;

    }

    @Bean
    public DefaultErrorHandler errorHandler(DeadLetterPublishingRecoverer recoverer, ExponentialBackOff backOff) {
        DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, backOff);
        handler.addNotRetryableExceptions(IllegalArgumentException.class);
        return handler;
    }

    @Bean("dltProducerFactory")
    public ProducerFactory<String, Object> factory(KafkaProperties kafkaProperties) {
        Map<Class<?>, Serializer<?>> serializerMap = Map.of(byte[].class, new ByteArraySerializer(), TransactionEvent.class, new JacksonJsonSerializer<Object>());
        return new DefaultKafkaProducerFactory<>(kafkaProperties.buildProducerProperties(), new StringSerializer(), new DelegatingByTypeSerializer(serializerMap));
    }

    @Bean("dltKafkaTemplate")
    public KafkaTemplate<String, Object> dltKafkaTemplate(@Qualifier("dltProducerFactory") ProducerFactory<String, Object> factory) {
        return new KafkaTemplate<>(factory);
    }

    @Bean("normalTemplateProducer")
    public ProducerFactory<String, TransactionEvent> templateFactory(KafkaProperties properties) {
        return new DefaultKafkaProducerFactory<>(properties.buildProducerProperties());
    }

    @Bean("normalEventTemplate")
    public KafkaTemplate<String, TransactionEvent> kafkaTemplate(@Qualifier("normalTemplateProducer") ProducerFactory<String, TransactionEvent> transactionEventProducerFactory) {
        return new KafkaTemplate<>(transactionEventProducerFactory);
    }
}
