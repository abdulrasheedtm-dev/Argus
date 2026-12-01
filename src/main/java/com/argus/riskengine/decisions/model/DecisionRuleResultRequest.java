package com.argus.riskengine.decisions.model;

import com.argus.riskengine.common.exception.BadRequestException;
import tools.jackson.databind.JsonNode;

public record DecisionRuleResultRequest(Integer ruleVersionId, boolean triggered, Integer contributionScore,
                                        JsonNode evaluationDetails) {
    public DecisionRuleResultRequest {
        if (ruleVersionId == null || ruleVersionId <= 0) {
            throw new BadRequestException("Invalid decision rule result request");
        }
        if (contributionScore == null || contributionScore < 0) {
            throw new BadRequestException("Invalid decision rule result request");
        }
        if (evaluationDetails == null || evaluationDetails.isEmpty() || !evaluationDetails.isObject()) {
            throw new BadRequestException("Invalid decision rule result request");
        }
        evaluationDetails = evaluationDetails.deepCopy();
    }
}
