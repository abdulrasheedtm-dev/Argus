package com.argus.riskengine.evaluation.dto;

import com.argus.riskengine.common.exception.BadRequestException;
import org.springframework.util.StringUtils;

public record EvaluationRunCreateRequest(String runName) {
    public EvaluationRunCreateRequest {
        if (!StringUtils.hasText(runName) || runName.length() > 100) {
            throw new BadRequestException("Invalid evaluation run create request");
        }
    }
}
