package com.argus.riskengine.risk;

import com.argus.riskengine.risk.model.RiskSeverity;
import com.argus.riskengine.risk.model.RiskSignal;
import com.argus.riskengine.risk.model.RiskSignalType;
import com.argus.riskengine.risk.model.RuleVersionSnapshot;

import java.math.BigDecimal;
import java.util.Map;


public final class RiskExecutorSupport {
    private RiskExecutorSupport() {

    }

    public static long getLong(Map<String, Object> params, String key) {
        if (params == null || params.isEmpty() || key == null || key.trim()
                                                                    .isEmpty()) {
            throw new IllegalStateException("Invalid configurations");
        }
        Object value = params.get(key);
        if (value == null) {
            throw new IllegalStateException("Unexpected configuration value");
        }
        long convertedValue;
        BigDecimal temporary;
        if (value instanceof Number num) {
            temporary = new BigDecimal(num.toString());
            try {
                convertedValue = temporary.longValueExact();
            } catch (ArithmeticException e) {
                throw new IllegalStateException("Unexpected configuration value:", e);
            }
        } else {
            throw new IllegalStateException("Unexpected configuration value");
        }
        if (convertedValue <= 0) {
            throw new IllegalStateException("Unexpected configuration value");
        }
        return convertedValue;
    }

    public static BigDecimal getDecimal(Map<String, Object> params, String key) {
        if (params == null || params.isEmpty() || key == null || key.trim()
                                                                    .isEmpty()) {
            throw new IllegalStateException("Invalid configurations");
        }
        Object value = params.get(key);
        if (value == null) {
            throw new IllegalStateException("Unexpected configuration value");
        }
        BigDecimal convertedValue = null;
        if (value instanceof Number num) {
            try {
                convertedValue = new BigDecimal(num.toString());
            } catch (NumberFormatException e) {
                throw new IllegalStateException("Unexpected configuration value:", e);
            }
            if (convertedValue.signum() <= 0) {
                throw new IllegalStateException("Unexpected configuration value");
            }
        } else {
            throw new IllegalStateException("Unexpected configuration value");
        }
        return convertedValue;
    }

    public static RiskSeverity getSeverity(Map<String, Object> params) {
        if (params == null || params.isEmpty()) {
            throw new IllegalStateException("Invalid configurations");
        }
        Object severity = params.get("severity");
        if (severity == null || severity.toString()
                                        .trim()
                                        .isEmpty()) {
            throw new IllegalStateException("Unexpected configuration value");
        }
        RiskSeverity convertedSeverity = null;
        if (severity instanceof String string) {
            try {
                convertedSeverity = RiskSeverity.valueOf(string.trim());
            } catch (IllegalArgumentException e) {
                throw new IllegalStateException("Unexpected configuration value:", e);
            }
        } else if (severity instanceof RiskSeverity severity1) {
            convertedSeverity = severity1;
        } else {
            throw new IllegalStateException("Unexpected configuration value");
        }
        return convertedSeverity;
    }

    public static int getScore(Map<String, Object> params) {
        if (params == null || params.isEmpty()) {
            throw new IllegalStateException("Invalid configurations");
        }
        Object value = params.get("score");
        int convertedScore = 0;
        BigDecimal temporary;
        if (value instanceof Number num) {
            temporary = new BigDecimal(num.toString());
            try {
                convertedScore = temporary.intValueExact();
            } catch (ArithmeticException e) {
                throw new IllegalStateException("Unexpected configuration value:", e);
            }
            if (convertedScore <= 0 || convertedScore > 100) {
                throw new IllegalStateException("Unexpected configuration value");
            }
        } else {
            throw new IllegalStateException("Unexpected configuration value");
        }
        return convertedScore;
    }

    public static RiskSignal notTriggered(RuleVersionSnapshot ruleVersionSnapshot, RiskSignalType riskSignalType) {
        if (ruleVersionSnapshot == null || riskSignalType == null) {
            throw new IllegalStateException("Invalid configurations");
        }
        return new RiskSignal(ruleVersionSnapshot.ruleCode(), ruleVersionSnapshot.version(), false, null, 0, Map.of(), riskSignalType);
    }

    public static RiskSignal triggered(RuleVersionSnapshot ruleVersionSnapshot, RiskSignalType signalType, Map<String, Object> params, Map<String, Object> evidence) {
        if (ruleVersionSnapshot == null || signalType == null || params == null || params.isEmpty() || evidence == null || evidence.isEmpty()) {
            throw new IllegalStateException("Invalid configurations");
        }
        RiskSeverity severity = getSeverity(params);
        int score = getScore(params);
        return new RiskSignal(ruleVersionSnapshot.ruleCode(), ruleVersionSnapshot.version(), true, severity, score, evidence, signalType);
    }
}
