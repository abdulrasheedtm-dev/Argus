package com.argus.riskengine.groundtruth.dto;

import com.argus.riskengine.common.enums.ActualOutcome;
import org.springframework.util.StringUtils;


import java.time.LocalDateTime;

public record GroundTruthResponse(Integer id, Integer decisionId, ActualOutcome actualOutcome, Integer verifiedByUserId,
                                  String verificationSource, String notes, LocalDateTime verifiedAt,
                                  LocalDateTime createdAt) {
    public GroundTruthResponse {
        if (id == null || id <= 0 || decisionId == null || decisionId <= 0 || actualOutcome == null || verifiedByUserId == null || verifiedByUserId <= 0 || !StringUtils.hasText(verificationSource) || verificationSource.length() > 255 || verifiedAt == null || createdAt == null) {
            throw new IllegalStateException("Invalid ground truth response");
        }
    }
}
