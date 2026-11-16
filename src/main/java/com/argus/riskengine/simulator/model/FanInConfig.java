package com.argus.riskengine.simulator.model;

import java.util.List;

public record FanInConfig(List<Integer> sourceAccountIds, Integer recipientId) implements FraudScenarioConfiguration {
    public FanInConfig {
        sourceAccountIds = List.copyOf(sourceAccountIds);
    }

    @Override
    public FraudScenarioType getScenarioType() {
        return FraudScenarioType.FAN_IN;
    }
}
