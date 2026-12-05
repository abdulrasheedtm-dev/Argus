package com.argus.riskengine.simulator.service;

import com.argus.riskengine.common.exception.BadRequestException;
import com.argus.riskengine.simulator.model.NewPayeeHighAmountConfig;
import com.argus.riskengine.simulator.model.TransactionEvent;
import com.argus.riskengine.simulator.model.TransactionEventRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.List;

@Service
public class NewPayeeHighAmountExecutor implements FraudScenarioExecutor<NewPayeeHighAmountConfig> {
    private final TransactionEventGenerator eventGenerator;
    private final BigDecimal maxAmount;
    private final SimulatorAccountRegistry simulatorAccountRegistry;
    private final BigDecimal highAmountThreshold;

    public NewPayeeHighAmountExecutor(TransactionEventGenerator eventGenerator, @Value("${SIMULATOR_FRAUD_MAX_AMOUNT}") BigDecimal maxAmount, SimulatorAccountRegistry simulatorAccountRegistry, @Value("${SIMULATOR_HIGH_AMOUNT_THRESHOLD}") BigDecimal highAmountThreshold) {
        this.eventGenerator = eventGenerator;
        this.maxAmount = maxAmount;
        this.simulatorAccountRegistry = simulatorAccountRegistry;
        this.highAmountThreshold = highAmountThreshold;
    }


    @Override
    public List<TransactionEvent> generateTransactionEvents(NewPayeeHighAmountConfig scenario) {
        if (scenario == null || scenario.amount() == null || scenario.sourceAccountId() == null || scenario.newRecipientId() == null || scenario.amount()
                                                                                                                                                .signum() <= 0 || scenario.sourceAccountId()
                                                                                                                                                                          .equals(scenario.newRecipientId()) || scenario.amount()
                                                                                                                                                                                                                        .compareTo(highAmountThreshold) < 0 || maxAmount.compareTo(scenario.amount()) < 0) {
            throw new BadRequestException("Invalid New Payee Configuration");
        }
        Instant transactionTimestamp = Instant.now();
        List<Integer> eligibleRecipients = simulatorAccountRegistry.getEligibleRecipients(scenario.sourceAccountId());
        if (!eligibleRecipients.contains(scenario.newRecipientId())) {
            throw new BadRequestException("Invalid ID");
        }
        TransactionEventRequest request = new TransactionEventRequest(null, null, scenario.sourceAccountId(), scenario.newRecipientId(), scenario.amount(), null, transactionTimestamp, null, null, null);
        return Collections.singletonList(eventGenerator.generateEvent(request));

    }

    @Override
    public Class<NewPayeeHighAmountConfig> getConfigurationType() {
        return NewPayeeHighAmountConfig.class;
    }
}
