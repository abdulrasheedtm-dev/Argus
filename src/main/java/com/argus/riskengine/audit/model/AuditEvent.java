package com.argus.riskengine.audit.model;

import org.springframework.util.StringUtils;
import tools.jackson.databind.JsonNode;

public record AuditEvent(Integer actorUserId, String action, String entityType, String entityId, JsonNode details,
                         String ipAddress) {
    public AuditEvent {
        if (details == null) {
            throw new IllegalArgumentException("Details cannot be null");
        }
        details = details.deepCopy();
        if (!StringUtils.hasText(action) || !StringUtils.hasText(entityId) || !StringUtils.hasText(entityType)) {
            throw new IllegalArgumentException("Invalid Audit event");
        }
        if (actorUserId != null && actorUserId <= 0) {
            throw new IllegalArgumentException("Actor user id cannot be negative or zero");
        }
    }
}
