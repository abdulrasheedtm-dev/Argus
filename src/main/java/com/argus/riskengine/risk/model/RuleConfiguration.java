package com.argus.riskengine.risk.model;

import java.util.Map;

public record RuleConfiguration(Map<String, Object> parameters) {
    public RuleConfiguration {
        if (parameters == null) {
            throw new IllegalArgumentException("Rule configuration cannot be null");
        }
        parameters = Map.copyOf(parameters);
        if (parameters.isEmpty()) {
            throw new IllegalArgumentException("Rule configuration cannot be empty");
        }
    }
}
