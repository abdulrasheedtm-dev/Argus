package com.argus.riskengine.decisions.dto;


import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public record DecisionRuleResultResponse(Integer decisionResultId, Integer ruleVersionId, String ruleCode,
                                         Integer ruleVersion, boolean triggered, Integer contributionScore,
                                         Map<String, Object> evaluationDetails) {
    public DecisionRuleResultResponse {
        if (evaluationDetails == null || evaluationDetails.isEmpty()) {
            throw new IllegalArgumentException("Invalid evaluation details");
        }
        evaluationDetails = Collections.unmodifiableMap(new HashMap<>(evaluationDetails));
    }
}
