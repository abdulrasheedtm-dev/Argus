package com.argus.riskengine.cases.dto;

import com.argus.riskengine.common.enums.CasePriority;
import com.argus.riskengine.common.enums.CaseStatus;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

public record CaseResponse(Integer id, String caseReference, String title, String description, CaseStatus status,
                           CasePriority priority, Integer assignedTo, LocalDateTime createdAt, LocalDateTime updatedAt,
                           LocalDateTime closedAt) {

    public CaseResponse {
        if (id == null || id <= 0 || !StringUtils.hasText(caseReference) || !StringUtils.hasText(title) || !StringUtils.hasText(description) || status == null || priority == null || createdAt == null || updatedAt == null) {
            throw new IllegalStateException("Invalid case response");
        }
        if (status.equals(CaseStatus.OPEN) || status.equals(CaseStatus.INVESTIGATING)) {
            if (closedAt != null) {
                throw new IllegalStateException("Invalid case response");
            }
        }
        if (status.equals(CaseStatus.CLOSED)) {
            if (closedAt == null) {
                throw new IllegalStateException("Invalid case response");
            }
        }
        if (assignedTo != null && assignedTo <= 0) {
            throw new IllegalStateException("Invalid case response");
        }

    }
}
