package com.argus.riskengine.simulator.service;

import com.argus.riskengine.common.exception.BadRequestException;
import com.argus.riskengine.simulator.model.FanOutConfig;
import com.argus.riskengine.simulator.model.TransactionEvent;
import com.argus.riskengine.simulator.model.TransactionEventRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class FanOutExecutor implements FraudScenarioExecutor<FanOutConfig> {
    private final TransactionEventGenerator eventGenerator;
    private final BigDecimal minAmount;
    private final BigDecimal maxAmount;
    private final SimulatorAccountRegistry simulatorAccountRegistry;

    public FanOutExecutor(TransactionEventGenerator eventGenerator, @Value("${SIMULATOR_MIN_AMOUNT}") BigDecimal minAmount, @Value("${SIMULATOR_MAX_AMOUNT}") BigDecimal maxAmount, SimulatorAccountRegistry simulatorAccountRegistry) {
        this.eventGenerator = eventGenerator;
        this.minAmount = minAmount;
        this.maxAmount = maxAmount;
        this.simulatorAccountRegistry = simulatorAccountRegistry;
    }

    @Override
    public List<TransactionEvent> generateTransactionEvents(FanOutConfig scenario) {
        if (scenario == null || scenario.recipientIds()
                                        .isEmpty() || scenario.sourceAccountId() == null) {
            throw new BadRequestException("Invalid Fan Out Configuration");
        }
        Instant startedAt = Instant.now();
        List<TransactionEvent> events = new ArrayList<>(scenario.recipientIds()
                                                                .size());
        long minCents = minAmount.movePointRight(2)
                                 .longValueExact();
        long maxCents = maxAmount.movePointRight(2)
                                 .longValueExact();
        List<Integer> eligibleRecipients = simulatorAccountRegistry.getEligibleRecipients(scenario.sourceAccountId());
        Set<Integer> seenRecipientIds = new HashSet<>();
        for (int j = 0; j < scenario.recipientIds()
                                    .size(); j++) {
            if (!eligibleRecipients.contains(scenario.recipientIds()
                                                     .get(j))) {
                throw new BadRequestException("Invalid Recipient ID");
            }
            if (!seenRecipientIds.add(scenario.recipientIds()
                                              .get(j))) {
                throw new BadRequestException("Duplicate Recipient ID");
            }
        }
        for (int i = 0; i < scenario.recipientIds()
                                    .size(); i++) {
            Instant transactionTimestamp = startedAt.plusMillis((long) i * 3000);
            long randomAmount = ThreadLocalRandom.current()
                                                 .nextLong(minCents, maxCents + 1);
            BigDecimal newAmount = BigDecimal.valueOf(randomAmount, 2);
            TransactionEventRequest request = new TransactionEventRequest(null, null, scenario.sourceAccountId(), scenario.recipientIds()
                                                                                                                          .get(i), newAmount, null, transactionTimestamp, null, null, null);
            TransactionEvent newEvent = eventGenerator.generateEvent(request);
            events.add(newEvent);
        }
        return events;
    }

    @Override
    public Class<FanOutConfig> getConfigurationType() {
        return FanOutConfig.class;
    }
}
