package com.argus.riskengine.simulator.model;

import java.math.BigDecimal;

public record FlaggedRecipientConfig(Integer senderAccountId, Integer flaggedRecipientId,
                                     BigDecimal amount) implements FraudScenarioConfiguration {
    @Override
    public FraudScenarioType getScenarioType() {
        return FraudScenarioType.FLAGGED_RECIPIENT;
    }
}
