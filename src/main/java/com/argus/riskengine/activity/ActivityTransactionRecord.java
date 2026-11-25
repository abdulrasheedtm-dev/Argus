package com.argus.riskengine.activity;

import java.math.BigDecimal;
import java.time.Instant;

public record ActivityTransactionRecord(String transactionId, Integer accountId, Integer recipientId, BigDecimal amount,
                                        String currency, Instant timestamp, Integer deviceId, String ipAddress) {
}
