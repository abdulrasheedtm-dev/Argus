package com.argus.riskengine.rules.dto;

import java.time.LocalDateTime;

public record RuleResponse(Integer id, String ruleCode, String ruleName, String description, boolean enabled,
                           Integer activeVersion, LocalDateTime createdAt, LocalDateTime updatedAt) {
}
