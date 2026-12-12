package com.argus.riskengine.audit.model;

import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public record AuditEvent(Integer actorUserId, String action, String entityType, String entityId,
                         Map<String, Object> details, String ipAddress) {
    public AuditEvent {
        if (details == null || details.isEmpty()) {
            throw new IllegalArgumentException("Audit details cannot be null or empty");
        }
        details = Collections.unmodifiableMap(new HashMap<>(details));
        if (!StringUtils.hasText(action) || !StringUtils.hasText(entityId) || !StringUtils.hasText(entityType)) {
            throw new IllegalArgumentException("Invalid Audit event");
        }
        if (actorUserId != null && actorUserId <= 0) {
            throw new IllegalArgumentException("Actor user id cannot be negative or zero");
        }
    }
}
