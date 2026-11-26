package com.argus.riskengine.risk.model;


import org.springframework.util.StringUtils;

public record RuleVersionSnapshot(Integer id, String ruleCode, Integer version, RuleConfiguration configuration) {
    public RuleVersionSnapshot {
        if (id == null || ruleCode == null || version == null || configuration == null) {
            throw new IllegalArgumentException("Invalid rule version record");
        }
        if (id <= 0) {
            throw new IllegalArgumentException("Id must be greater than zero");
        }
        if (!StringUtils.hasText(ruleCode)) {
            throw new IllegalArgumentException("Rule code cannot be empty");
        }
        if (version <= 0) {
            throw new IllegalArgumentException("Version must be greater than zero");
        }
    }
}
