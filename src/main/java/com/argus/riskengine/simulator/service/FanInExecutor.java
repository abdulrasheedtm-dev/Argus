package com.argus.riskengine.simulator.service;

import com.argus.riskengine.common.exception.BadRequestException;
import com.argus.riskengine.simulator.model.FanInConfig;
import com.argus.riskengine.simulator.model.TransactionEvent;
import com.argus.riskengine.simulator.model.TransactionEventRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class FanInExecutor implements FraudScenarioExecutor<FanInConfig> {
    private final TransactionEventGenerator eventGenerator;
    private final BigDecimal minAmount;
    private final BigDecimal maxAmount;
    private final SimulatorAccountRegistry simulatorAccountRegistry;

    public FanInExecutor(TransactionEventGenerator eventGenerator, @Value("${SIMULATOR_MIN_AMOUNT}") BigDecimal minAmount, @Value("${SIMULATOR_MAX_AMOUNT}") BigDecimal maxAmount, SimulatorAccountRegistry simulatorAccountRegistry) {
        this.eventGenerator = eventGenerator;
        this.minAmount = minAmount;
        this.maxAmount = maxAmount;
        this.simulatorAccountRegistry = simulatorAccountRegistry;
    }

    @Override
    public List<TransactionEvent> generateTransactionEvents(FanInConfig scenario) {
        if (scenario == null || scenario.sourceAccountIds()
                                        .isEmpty() || scenario.recipientId() == null) {
            throw new BadRequestException("Invalid Fan In Configuration");
        }
        Instant startedAt = Instant.now();
        List<TransactionEvent> events = new ArrayList<>(scenario.sourceAccountIds()
                                                                .size());
        long minCents = minAmount.movePointRight(2)
                                 .longValueExact();
        long maxCents = maxAmount.movePointRight(2)
                                 .longValueExact();
        List<Integer> eligibleRecipients = simulatorAccountRegistry.getEligibleRecipients(scenario.recipientId());
        Set<Integer> seenSourceAccountIds = new HashSet<>();
        for (int j = 0; j < scenario.sourceAccountIds()
                                    .size(); j++) {
            if (!eligibleRecipients.contains(scenario.sourceAccountIds()
                                                     .get(j))) {
                throw new BadRequestException("Invalid Source Account ID");
            }
            if (!seenSourceAccountIds.add(scenario.sourceAccountIds()
                                                  .get(j))) {
                throw new BadRequestException("Duplicate Source Account ID");
            }
        }
        for (int i = 0; i < scenario.sourceAccountIds()
                                    .size(); i++) {
            Instant transactionTimestamp = startedAt.plusMillis((long) i * 3000);
            long randomAmount = ThreadLocalRandom.current()
                                                 .nextLong(minCents, maxCents + 1);
            BigDecimal newAmount = BigDecimal.valueOf(randomAmount, 2);
            TransactionEventRequest request = new TransactionEventRequest(null, null, scenario.sourceAccountIds()
                                                                                              .get(i), scenario.recipientId(), newAmount, null, transactionTimestamp, null, null, null);
            TransactionEvent event = eventGenerator.generateEvent(request);
            events.add(event);
        }
        return events;
    }

    @Override
    public Class<FanInConfig> getConfigurationType() {
        return FanInConfig.class;
    }
}
