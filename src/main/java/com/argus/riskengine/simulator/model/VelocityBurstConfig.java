package com.argus.riskengine.simulator.model;

public record VelocityBurstConfig(Integer sourceAccountId, Integer transactionCount,
                                  Long intervalBetweenTransactionsMs) implements FraudScenarioConfiguration {
    @Override
    public FraudScenarioType getScenarioType() {
        return FraudScenarioType.VELOCITY_BURST;
    }
}
