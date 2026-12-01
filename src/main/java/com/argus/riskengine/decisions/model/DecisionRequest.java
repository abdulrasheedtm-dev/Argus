package com.argus.riskengine.decisions.model;

import com.argus.riskengine.common.exception.BadRequestException;
import org.springframework.util.StringUtils;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DecisionRequest(String sourceSystem, String transactionId, String senderId, String receiverId,
                              BigDecimal amount, String currency, LocalDateTime transactionTimestamp, Integer riskScore,
                              DecisionOutcome decision, JsonNode decisionReasons) {
    public DecisionRequest {
        if (!StringUtils.hasText(sourceSystem) || !StringUtils.hasText(transactionId) || !StringUtils.hasText(senderId) || !StringUtils.hasText(receiverId) || !StringUtils.hasText(currency)) {
            throw new BadRequestException("Invalid decision request");
        }
        if (!currency.equals("INR")) {
            throw new BadRequestException("Invalid decision request");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new BadRequestException("Invalid decision request");
        }
        if (transactionTimestamp == null) {
            throw new BadRequestException("Invalid decision request");
        }
        if (riskScore == null || riskScore < 0 || riskScore > 100) {
            throw new BadRequestException("Invalid decision request");
        }
        if (decision == null) {
            throw new BadRequestException("Invalid decision request");
        }
        if (decisionReasons == null || decisionReasons.isEmpty() || !decisionReasons.isObject()) {
            throw new BadRequestException("Invalid decision request");
        }
        decisionReasons = decisionReasons.deepCopy();
    }

}
