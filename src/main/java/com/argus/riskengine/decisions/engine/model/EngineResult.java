package com.argus.riskengine.decisions.engine.model;

import com.argus.riskengine.common.enums.AlertSeverity;
import com.argus.riskengine.decisions.model.DecisionOutcome;
import com.argus.riskengine.decisions.model.DecisionRequest;
import com.argus.riskengine.decisions.model.DecisionRuleResultRequest;

import java.util.List;

public record EngineResult(DecisionRequest request, List<DecisionRuleResultRequest> ruleResultRequestList,
                           DecisionOutcome decisionOutcome, int riskScore, AlertSeverity alertSeverity) {
    public EngineResult {
        if (request == null || ruleResultRequestList == null || decisionOutcome == null || ruleResultRequestList.isEmpty()) {
            throw new IllegalArgumentException("Invalid engine result credentials");
        }
        ruleResultRequestList = List.copyOf(ruleResultRequestList);
        if (riskScore < 0 || riskScore > 100) {
            throw new IllegalArgumentException("Invalid engine result credentials");
        }
        if (!request.riskScore()
                    .equals(riskScore)) {
            throw new IllegalArgumentException("Invalid engine result credentials");
        }
        if (!request.decision()
                    .equals(decisionOutcome)) {
            throw new IllegalArgumentException("Invalid engine result credentials");
        }
        if (decisionOutcome.equals(DecisionOutcome.ALLOW) && alertSeverity != null) {
            throw new IllegalArgumentException("Invalid engine result credentials");
        }
        if (!decisionOutcome.equals(DecisionOutcome.ALLOW) && alertSeverity == null) {
            throw new IllegalArgumentException("Invalid engine result credentials");
        }
    }
}
