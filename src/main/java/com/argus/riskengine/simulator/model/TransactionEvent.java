package com.argus.riskengine.simulator.model;


import java.math.BigDecimal;
import java.time.Instant;

public record TransactionEvent(String transactionId, String sourceSystem, Integer accountId, Integer recipientId,
                               BigDecimal amount, String currency, Instant timestamp, Integer deviceId,
                               String ipAddress, String channel) {
}
