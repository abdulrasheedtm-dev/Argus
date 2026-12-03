package com.argus.riskengine.cases.dto;

import com.argus.riskengine.common.enums.CaseStatus;
import com.argus.riskengine.common.exception.BadRequestException;

public record CaseStatusUpdateRequest(CaseStatus status) {
    public CaseStatusUpdateRequest {
        if (status == null) {
            throw new BadRequestException("Invalid status update request");
        }
    }
}
