package com.argus.riskengine.rules.dto;


import java.time.LocalDateTime;
import java.util.Map;

public record RuleVersionResponse(Integer id, Integer ruleId, String ruleCode, Map<String, Object> configuration,
                                  Integer version, Integer createdBy, LocalDateTime createdAt) {
}
