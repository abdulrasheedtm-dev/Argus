package com.argus.riskengine.cases.dto;

import com.argus.riskengine.common.exception.BadRequestException;

public record CaseAlertLinkRequest(Integer alertId) {
    public CaseAlertLinkRequest {
        if (alertId == null || alertId <= 0) {
            throw new BadRequestException("Invalid alert link request");
        }
    }
}
