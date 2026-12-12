package com.argus.riskengine.ingestion;

import com.argus.riskengine.ingestion.service.TransactionProcessingService;
import com.argus.riskengine.simulator.model.TransactionEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class EventConsumer {
    private final TransactionProcessingService transactionProcessingService;

    public EventConsumer(TransactionProcessingService transactionProcessingService) {
        this.transactionProcessingService = transactionProcessingService;
    }

    @KafkaListener(topics = "${argus.kafka.topic}")
    public void eventConsumer(TransactionEvent event) {
        transactionProcessingService.orchestrateDownstream(event);
    }
}
