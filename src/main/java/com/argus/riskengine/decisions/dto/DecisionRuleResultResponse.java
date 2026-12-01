package com.argus.riskengine.decisions.dto;

import tools.jackson.databind.JsonNode;

public record DecisionRuleResultResponse(Integer decisionResultId, Integer ruleVersionId, String ruleCode,
                                         Integer ruleVersion, boolean triggered, Integer contributionScore,
                                         JsonNode evaluationDetail) {
    public DecisionRuleResultResponse {
        if (evaluationDetail == null) {
            throw new IllegalArgumentException("Invalid evaluation details");
        }
        evaluationDetail = evaluationDetail.deepCopy();
    }
}
