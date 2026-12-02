package com.argus.riskengine.alerts.dto;

import com.argus.riskengine.common.enums.AlertStatus;
import com.argus.riskengine.common.exception.BadRequestException;

public record AlertStatusUpdateRequest(AlertStatus status) {
    public AlertStatusUpdateRequest {
        if (status == null) {
            throw new BadRequestException("Invalid status update request");
        }
    }
}
