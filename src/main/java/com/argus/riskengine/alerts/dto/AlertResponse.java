package com.argus.riskengine.alerts.dto;

import com.argus.riskengine.common.enums.AlertSeverity;
import com.argus.riskengine.common.enums.AlertStatus;
import com.argus.riskengine.common.exception.BadRequestException;

import java.time.LocalDateTime;

public record AlertResponse(Integer id, Integer decisionId, AlertSeverity severity, AlertStatus status,
                            LocalDateTime createdAt, LocalDateTime updatedAt) {

    public AlertResponse {
        if (decisionId == null || decisionId <= 0 || severity == null || status == null || createdAt == null || updatedAt == null || id == null || id <= 0) {
            throw new BadRequestException("Invalid alert response");
        }
    }
}
