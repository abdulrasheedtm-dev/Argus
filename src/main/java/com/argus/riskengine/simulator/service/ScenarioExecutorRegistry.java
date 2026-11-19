package com.argus.riskengine.simulator.service;

import com.argus.riskengine.common.exception.BadRequestException;
import com.argus.riskengine.simulator.model.FraudScenarioConfiguration;
import com.argus.riskengine.simulator.model.FraudScenarioType;
import com.argus.riskengine.simulator.model.TransactionEvent;
import org.springframework.stereotype.Service;

import java.util.EnumMap;
import java.util.List;

@Service
public class ScenarioExecutorRegistry {

    private final EnumMap<FraudScenarioType, FraudScenarioExecutor<?>> executors;

    public ScenarioExecutorRegistry(VelocityBurstExecutor velocityBurstExecutor, FanOutExecutor fanOutExecutor, FanInExecutor fanInExecutor, StructuringExecutor structuringExecutor, NewPayeeHighAmountExecutor newPayeeHighAmountExecutor, AccountTakeoverExecutor accountTakeoverExecutor, FlaggedRecipientExecutor flaggedRecipientExecutor) {
        executors = new EnumMap<>(FraudScenarioType.class);
        executors.put(FraudScenarioType.VELOCITY_BURST, velocityBurstExecutor);
        executors.put(FraudScenarioType.FAN_OUT, fanOutExecutor);
        executors.put(FraudScenarioType.FAN_IN, fanInExecutor);
        executors.put(FraudScenarioType.STRUCTURING, structuringExecutor);
        executors.put(FraudScenarioType.NEW_PAYEE_HIGH_AMOUNT, newPayeeHighAmountExecutor);
        executors.put(FraudScenarioType.ACCOUNT_TAKEOVER, accountTakeoverExecutor);
        executors.put(FraudScenarioType.FLAGGED_RECIPIENT, flaggedRecipientExecutor);
    }

    public FraudScenarioExecutor<?> getExecutorForScenario(FraudScenarioConfiguration scenarioConfiguration) {
        if (scenarioConfiguration == null) {
            throw new BadRequestException("Invalid Scenario Configuration");
        }
        FraudScenarioType type = scenarioConfiguration.getScenarioType();
        if (type == null) {
            throw new BadRequestException("Invalid Scenario Type");
        }
        return getExecutor(type);
    }

    public FraudScenarioExecutor<?> getExecutor(FraudScenarioType scenarioType) {
        if (scenarioType == null) {
            throw new BadRequestException("Invalid Scenario Type");
        }
        FraudScenarioExecutor<?> executor = executors.get(scenarioType);
        if (executor == null) {
            throw new BadRequestException("No Executors Registered For This Scenario");
        }
        return executor;
    }

    public List<TransactionEvent> executeScenario(FraudScenarioConfiguration fraudScenarioConfiguration) {
        FraudScenarioExecutor<?> executor = getExecutorForScenario(fraudScenarioConfiguration);
        return executeType(executor, fraudScenarioConfiguration);
    }


    private <T extends FraudScenarioConfiguration> List<TransactionEvent> executeType(FraudScenarioExecutor<T> executor, FraudScenarioConfiguration configuration) {
        if (configuration == null) {
            throw new BadRequestException("Invalid Scenario Configuration");
        }
        Class<T> classType = executor.getConfigurationType();
        if (!classType.isInstance(configuration)) {
            throw new BadRequestException("Invalid Scenario Type");
        }
        T typedConfiguration = classType.cast(configuration);
        return executor.generateTransactionEvents(typedConfiguration);
    }
}
