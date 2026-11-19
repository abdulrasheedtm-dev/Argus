package com.argus.riskengine.simulator.service;

import com.argus.riskengine.common.exception.BadRequestException;
import com.argus.riskengine.simulator.model.FlaggedRecipientConfig;
import com.argus.riskengine.simulator.model.TransactionEvent;
import com.argus.riskengine.simulator.model.TransactionEventRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Set;

@Service
public class FlaggedRecipientExecutor implements FraudScenarioExecutor<FlaggedRecipientConfig> {
    private final TransactionEventGenerator eventGenerator;
    private final BigDecimal minAmount;
    private final BigDecimal maxAmount;
    private final SimulatorAccountRegistry simulatorAccountRegistry;
    private final FlaggedRecipientRegistry flaggedRecipientRegistry;

    public FlaggedRecipientExecutor(TransactionEventGenerator eventGenerator, @Value("${SIMULATOR_MIN_AMOUNT}") BigDecimal minAmount, @Value("${SIMULATOR_MAX_AMOUNT}") BigDecimal maxAmount, SimulatorAccountRegistry simulatorAccountRegistry, FlaggedRecipientRegistry flaggedRecipientRegistry) {
        this.eventGenerator = eventGenerator;
        this.minAmount = minAmount;
        this.maxAmount = maxAmount;
        this.simulatorAccountRegistry = simulatorAccountRegistry;
        this.flaggedRecipientRegistry = flaggedRecipientRegistry;
    }

    @Override
    public List<TransactionEvent> generateTransactionEvents(FlaggedRecipientConfig scenario) {
        if (scenario == null || scenario.flaggedRecipientId() == null || scenario.amount() == null || scenario.senderAccountId() == null || scenario.amount()
                                                                                                                                                    .signum() <= 0 || scenario.amount()
                                                                                                                                                                              .compareTo(minAmount) < 0 || scenario.amount()
                                                                                                                                                                                                                   .compareTo(maxAmount) > 0 || scenario.amount()
                                                                                                                                                                                                                                                        .scale() > 2) {
            throw new BadRequestException("Invalid Flagged Recipient Configuration");
        }
        Instant transactionTimestamp = Instant.now();
        List<Integer> eligibleRecipients = simulatorAccountRegistry.getEligibleRecipients(scenario.senderAccountId());
        Set<Integer> allFlaggedIds = flaggedRecipientRegistry.getAllFlaggedRecipientIds();
        if (!eligibleRecipients.contains(scenario.flaggedRecipientId())) {
            throw new BadRequestException("Invalid ID");
        }
        if (!allFlaggedIds.contains(scenario.flaggedRecipientId())) {
            throw new BadRequestException("Invalid Recipient ID");
        }
        TransactionEventRequest request = new TransactionEventRequest(null, null, scenario.senderAccountId(), scenario.flaggedRecipientId(), scenario.amount(), null, transactionTimestamp, null, null, null);
        TransactionEvent event = eventGenerator.generateEvent(request);
        return Collections.singletonList(event);
    }

    @Override
    public Class<FlaggedRecipientConfig> getConfigurationType() {
        return FlaggedRecipientConfig.class;
    }
}
