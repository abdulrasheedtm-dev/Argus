package com.argus.riskengine.rules.model;

import org.springframework.util.StringUtils;
import tools.jackson.databind.JsonNode;

public record RuleRequest(String ruleCode, String ruleName, String description, JsonNode configuration) {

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
        if (!configuration.isObject()) {
            throw new IllegalArgumentException("Invalid json object");
        }
        if (configuration.isEmpty()) {
            throw new IllegalArgumentException("Configuration cannot be null or empty");
        }
        configuration = configuration().deepCopy();
    }
}
