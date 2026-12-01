package com.argus.riskengine.rules.dto;

import tools.jackson.databind.JsonNode;

public record RuleConfigurationUpdateRequest(JsonNode configuration) {
    public RuleConfigurationUpdateRequest {
        if (configuration == null || !configuration.isObject() || configuration.isEmpty()) {
            throw new IllegalArgumentException("Invalid configuration update request");
        }
    }
}
