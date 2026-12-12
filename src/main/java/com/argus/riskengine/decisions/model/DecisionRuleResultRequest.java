package com.argus.riskengine.decisions.model;

import com.argus.riskengine.common.exception.BadRequestException;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public record DecisionRuleResultRequest(Integer ruleVersionId, boolean triggered, Integer contributionScore,
                                        Map<String, Object> evaluationDetails) {
    public DecisionRuleResultRequest {
        if (ruleVersionId == null || ruleVersionId <= 0) {
            throw new BadRequestException("Invalid decision rule result request");
        }
        if (contributionScore == null || contributionScore < 0) {
            throw new BadRequestException("Invalid decision rule result request");
        }
        if (evaluationDetails == null || evaluationDetails.isEmpty()) {
            throw new BadRequestException("Invalid decision rule result request");
        }
        evaluationDetails = Collections.unmodifiableMap(new HashMap<>(evaluationDetails));
    }
}
