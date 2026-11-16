package com.argus.riskengine.simulator.model;

import java.math.BigDecimal;

public record StructuringConfig(Integer sourceAccountId, Integer recipientId, Integer transactionCount,
                                BigDecimal targetCumulativeAmount,
                                Long scenarioWindowMs) implements FraudScenarioConfiguration {
    @Override
    public FraudScenarioType getScenarioType() {
        return FraudScenarioType.STRUCTURING;
    }
}
