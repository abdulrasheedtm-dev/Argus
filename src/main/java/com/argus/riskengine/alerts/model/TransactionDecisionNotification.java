package com.argus.riskengine.alerts.model;

import com.argus.riskengine.common.enums.DecisionType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

public record TransactionDecisionNotification(String transactionId, Integer decisionId, DecisionType decision,
                                              BigDecimal riskScore, List<String> triggeredRules,
                                              LocalDateTime timestamp) {
    public TransactionDecisionNotification {
        triggeredRules = List.copyOf(triggeredRules);
    }
}
