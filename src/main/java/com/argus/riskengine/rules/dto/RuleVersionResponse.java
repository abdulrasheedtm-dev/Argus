package com.argus.riskengine.rules.dto;

import tools.jackson.databind.JsonNode;

import java.time.LocalDateTime;

public record RuleVersionResponse(Integer id, Integer ruleId, String ruleCode, JsonNode configuration, Integer version,
                                  Integer createdBy, LocalDateTime createdAt) {
}
