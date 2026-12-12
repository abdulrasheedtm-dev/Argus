package com.argus.riskengine.rules.model;

import org.springframework.util.StringUtils;

import java.util.Map;

public record RuleRequest(String ruleCode, String ruleName, String description, Map<String, Object> configuration) {

    public RuleRequest {
        if (!StringUtils.hasText(ruleCode) || !StringUtils.hasText(ruleName) || !StringUtils.hasText(description)) {
            throw new IllegalArgumentException("Invalid rule request");
        }
        ruleName = ruleName.trim();
        ruleCode = ruleCode.trim();
        description = description.trim();
        if (configuration == null) {
            throw new IllegalArgumentException("Configuration cannot be null or empty");
        }
        if (configuration.isEmpty()) {
            throw new IllegalArgumentException("Configuration cannot be null or empty");
        }
    }
}
