package com.argus.riskengine.simulator.model;

import java.math.BigDecimal;

public record NewPayeeHighAmountConfig(Integer sourceAccountId, Integer newRecipientId,
                                       BigDecimal amount) implements FraudScenarioConfiguration {
    @Override
    public FraudScenarioType getScenarioType() {
        return FraudScenarioType.NEW_PAYEE_HIGH_AMOUNT;
    }
}
