package com.argus.riskengine.risk.model;

import org.springframework.util.StringUtils;

import java.util.Map;

public record RiskSignal(String ruleCode, Integer ruleVersion, boolean triggered, RiskSeverity severity,
                         int contributionScore, Map<String, Object> evidence, RiskSignalType signalType) {

    public RiskSignal {
        if (contributionScore < 0) {
            throw new IllegalArgumentException("Contribution score cannot be negative");
        }
        if (evidence == null) {
            throw new IllegalArgumentException("Evidence cannot be null");
        }
        if (triggered) {
            if (severity == null) {
                throw new IllegalArgumentException("A triggered signal must have a severity");
            }
            if (evidence.isEmpty()) {
                throw new IllegalArgumentException("Evidence cannot be empty");
            }
        }
        if (!triggered) {
            if (severity != null) {
                throw new IllegalArgumentException("A non triggered signal must not have a severity");
            }
            if (contributionScore != 0) {
                throw new IllegalArgumentException("A non triggered signal should not have a contribution score");
            }
        }
        if (!StringUtils.hasText(ruleCode)) {
            throw new IllegalArgumentException("Rule code cannot be empty");
        }
        if (ruleVersion == null) {
            throw new IllegalArgumentException("Rule version must not be null");
        }
        if (ruleVersion <= 0) {
            throw new IllegalArgumentException("Rule version must not be zero or negative");
        }
        if (signalType == null) {
            throw new IllegalArgumentException("Signal type cannot be null");
        }
        evidence = Map.copyOf(evidence);
    }
}
