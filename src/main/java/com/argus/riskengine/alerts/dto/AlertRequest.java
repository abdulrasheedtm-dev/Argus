package com.argus.riskengine.alerts.dto;

import com.argus.riskengine.common.enums.AlertSeverity;

public record AlertRequest(Integer decisionId, AlertSeverity severity) {
    public AlertRequest {
        if (decisionId == null || decisionId <= 0 || severity == null) {
            throw new IllegalStateException("Invalid alert request");
        }
    }
}
