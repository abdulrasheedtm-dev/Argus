package com.argus.riskengine.simulator.model;

import java.util.List;

public record FanOutConfig(Integer sourceAccountId, List<Integer> recipientIds) implements FraudScenarioConfiguration {
    public FanOutConfig {
        recipientIds = List.copyOf(recipientIds);
    }

    @Override
    public FraudScenarioType getScenarioType() {
        return FraudScenarioType.FAN_OUT;
    }
}
