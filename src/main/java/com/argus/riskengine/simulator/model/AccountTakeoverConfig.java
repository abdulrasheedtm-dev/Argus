package com.argus.riskengine.simulator.model;

import java.math.BigDecimal;

public record AccountTakeoverConfig(Integer accountId, Integer deviceId, String ipAddress, BigDecimal transactionAmount,
                                    Integer transactionCount) implements FraudScenarioConfiguration {
    @Override
    public FraudScenarioType getScenarioType() {
        return FraudScenarioType.ACCOUNT_TAKEOVER;
    }
}
