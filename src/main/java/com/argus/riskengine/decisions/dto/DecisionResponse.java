package com.argus.riskengine.decisions.dto;

import com.argus.riskengine.common.exception.BadRequestException;
import com.argus.riskengine.decisions.model.DecisionOutcome;
import tools.jackson.databind.JsonNode;


import java.time.LocalDateTime;

public record DecisionResponse(Integer id, String sourceSystem, String transactionId, Integer riskScore,
                               DecisionOutcome decision, JsonNode decisionReasons, LocalDateTime transactionTimestamp,
                               LocalDateTime decisionTimestamp) {
    public DecisionResponse {
        if (decisionReasons == null) {
            throw new BadRequestException("Invalid decision response");
        }
        decisionReasons = decisionReasons.deepCopy();
    }
}
