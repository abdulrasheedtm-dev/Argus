package com.argus.riskengine.simulator.labelstore;

import com.argus.riskengine.common.enums.ActualOutcome;
import com.argus.riskengine.common.exception.ConflictException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SimulatorLabelStore {

    private final Map<String, ActualOutcome> inMemoryLabelStore = new ConcurrentHashMap<>();

    public void storeLabel(String transactionId, ActualOutcome outcome) {
        if (outcome == null || !StringUtils.hasText(transactionId)) {
            throw new IllegalArgumentException("Invalid label configuration");
        }
        ActualOutcome actualOutcome = inMemoryLabelStore.putIfAbsent(transactionId.trim(), outcome);
        if (actualOutcome != null && !actualOutcome.equals(outcome)) {
            throw new ConflictException("Label mismatch. This transaction is already labeled");
        }
    }

    public Optional<ActualOutcome> getByTransactionId(String transactionId) {
        if (!StringUtils.hasText(transactionId)) {
            throw new IllegalArgumentException("Invalid transaction id");
        }
        return Optional.ofNullable(inMemoryLabelStore.get(transactionId.trim()));
    }

    public void deleteByTransactionId(String transactionId) {
        if (!StringUtils.hasText(transactionId)) {
            throw new IllegalArgumentException("Invalid transaction id");
        }
        inMemoryLabelStore.remove(transactionId);

    }
}
