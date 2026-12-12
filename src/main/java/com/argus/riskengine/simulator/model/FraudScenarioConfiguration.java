package com.argus.riskengine.simulator.model;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
@JsonSubTypes({@JsonSubTypes.Type(value = VelocityBurstConfig.class, name = "VELOCITY_BURST"), @JsonSubTypes.Type(value = FanOutConfig.class, name = "FAN_OUT"), @JsonSubTypes.Type(value = FanInConfig.class, name = "FAN_IN"), @JsonSubTypes.Type(value = StructuringConfig.class, name = "STRUCTURING"), @JsonSubTypes.Type(value = NewPayeeHighAmountConfig.class, name = "NEW_PAYEE_HIGH_AMOUNT"), @JsonSubTypes.Type(value = AccountTakeoverConfig.class, name = "ACCOUNT_TAKEOVER"), @JsonSubTypes.Type(value = FlaggedRecipientConfig.class, name = "FLAGGED_RECIPIENT")})
public sealed interface FraudScenarioConfiguration permits VelocityBurstConfig, FanOutConfig, FanInConfig, StructuringConfig, NewPayeeHighAmountConfig, AccountTakeoverConfig, FlaggedRecipientConfig {

    FraudScenarioType getScenarioType();
}
