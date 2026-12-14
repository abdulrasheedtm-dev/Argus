package com.argus.riskengine.decisions.dto;

import com.argus.riskengine.common.exception.BadRequestException;
import com.argus.riskengine.decisions.model.DecisionOutcome;


import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public record DecisionResponse(Integer id, String sourceSystem, String transactionId, String senderId,
                               String receiverId, BigDecimal amount, Integer riskScore, DecisionOutcome decision,
                               Map<String, Object> decisionReasons, LocalDateTime transactionTimestamp,
                               LocalDateTime decisionTimestamp) {
    public DecisionResponse {
        if (decisionReasons == null || decisionReasons.isEmpty()) {
            throw new BadRequestException("Invalid decision response");
        }
        decisionReasons = Collections.unmodifiableMap(new HashMap<>(decisionReasons));
    }
}
