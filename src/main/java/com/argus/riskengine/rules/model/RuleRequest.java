package com.argus.riskengine.rules.model;

import org.springframework.util.StringUtils;
import tools.jackson.databind.JsonNode;

public record RuleRequest(String ruleCode, String ruleName, String description, JsonNode configuration) {

    public RuleRequest {
        if (!StringUtils.hasText(ruleCode.trim()) || !StringUtils.hasText(ruleName.trim()) || !StringUtils.hasText(description.trim())) {
            throw new IllegalArgumentException("Invalid rule request");
        }
        ruleName = ruleName.trim();
        ruleCode = ruleCode.trim();
        description = description.trim();
        if (!configuration.isObject()) {
            throw new IllegalArgumentException("Invalid json object");
        }
        if (configuration == null || configuration().isEmpty()) {
            throw new IllegalArgumentException("Configuration cannot be null or empty");
        }
        configuration = configuration().deepCopy();
    }
}
