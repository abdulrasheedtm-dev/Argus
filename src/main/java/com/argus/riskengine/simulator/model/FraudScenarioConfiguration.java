package com.argus.riskengine.simulator.model;

public sealed interface FraudScenarioConfiguration permits VelocityBurstConfig, FanOutConfig, FanInConfig, StructuringConfig, NewPayeeHighAmountConfig, AccountTakeoverConfig, FlaggedRecipientConfig {

    FraudScenarioType getScenarioType();
}
