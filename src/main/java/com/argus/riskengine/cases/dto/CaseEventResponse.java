package com.argus.riskengine.cases.dto;

import com.argus.riskengine.common.enums.CaseEventType;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

public record CaseEventResponse(Integer eventId, Integer actorId, CaseEventType eventType, String description,
                                LocalDateTime createdAt) {
    public CaseEventResponse {
        if (eventId == null || eventId <= 0 || actorId == null || actorId <= 0 || eventType == null || !StringUtils.hasText(description) || createdAt == null) {
            throw new IllegalStateException("Invalid case event response");
        }
    }
}
