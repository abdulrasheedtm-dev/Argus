package com.argus.riskengine.cases.dto;

import com.argus.riskengine.common.exception.BadRequestException;
import org.springframework.util.StringUtils;

public record CaseInvestigationNoteRequest(String notes) {
    public CaseInvestigationNoteRequest {
        if (!StringUtils.hasText(notes)) {
            throw new BadRequestException("Invalid investigation notes request");
        }
    }
}
