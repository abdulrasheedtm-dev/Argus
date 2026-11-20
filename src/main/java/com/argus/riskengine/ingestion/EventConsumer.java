package com.argus.riskengine.ingestion;

import com.argus.riskengine.simulator.model.TransactionEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class EventConsumer {

    @KafkaListener(topics = "${argus.kafka.topic}")
    public void eventConsumer(TransactionEvent event) {
        
    }
}
