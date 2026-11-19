package com.argus.riskengine.simulator.service;

import com.argus.riskengine.simulator.model.FraudScenarioConfiguration;
import com.argus.riskengine.simulator.model.TransactionEvent;

import java.util.List;

public interface FraudScenarioExecutor<T extends FraudScenarioConfiguration> {

    List<TransactionEvent> generateTransactionEvents(T scenario);

    Class<T> getConfigurationType();

}
