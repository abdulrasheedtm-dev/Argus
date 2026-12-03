package com.argus.riskengine.cases.dto;

import com.argus.riskengine.common.exception.BadRequestException;

public record CaseAssignmentRequest(Integer id) {
    public CaseAssignmentRequest {
        if (id == null || id <= 0) {
            throw new BadRequestException("Invalid case assignment request");
        }
    }
}
