package com.argus.riskengine.decisions.mapper;

import com.argus.riskengine.decisions.dto.DecisionResponse;
import com.argus.riskengine.decisions.model.DecisionEntity;
import org.springframework.stereotype.Component;

@Component
public class DecisionResponseMapper {

    public DecisionResponse mapDecision(DecisionEntity entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Invalid decision map request");
        }
        return new DecisionResponse(entity.getId(), entity.getSourceSystem(), entity.getTransactionId(), entity.getSenderId(), entity.getReceiverId(), entity.getAmount(), entity.getRiskScore(), entity.getDecision(), entity.getDecisionReasons(), entity.getTransactionTimestamp(), entity.getDecisionTimestamp());
    }
}
