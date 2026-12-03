package com.argus.riskengine.groundtruth.dto;

import com.argus.riskengine.common.enums.ActualOutcome;
import com.argus.riskengine.common.exception.BadRequestException;
import org.springframework.util.StringUtils;

public record GroundTruthCreateRequest(Integer decisionId, ActualOutcome actualOutcome, String verificationSource,
                                       String notes) {
    public GroundTruthCreateRequest {
        if (decisionId == null || decisionId <= 0 || actualOutcome == null || !StringUtils.hasText(verificationSource) || verificationSource.length() > 255) {
            throw new BadRequestException("Invalid ground truth create request");
        }
    }
}
