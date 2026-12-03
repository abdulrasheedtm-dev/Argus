package com.argus.riskengine.cases.dto;

import com.argus.riskengine.common.enums.CasePriority;
import com.argus.riskengine.common.exception.BadRequestException;
import org.springframework.util.StringUtils;

public record CaseCreateRequest(String title, String description, CasePriority priority) {
    public CaseCreateRequest {
        if (!StringUtils.hasText(title) || !StringUtils.hasText(description) || priority == null || title.trim()
                                                                                                         .length() > 255) {
            throw new BadRequestException("Invalid case create request");
        }
    }
}
