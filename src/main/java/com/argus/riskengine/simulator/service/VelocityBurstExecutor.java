package com.argus.riskengine.simulator.service;

import com.argus.riskengine.common.exception.BadRequestException;
import com.argus.riskengine.simulator.model.TransactionEvent;
import com.argus.riskengine.simulator.model.TransactionEventRequest;
import com.argus.riskengine.simulator.model.VelocityBurstConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class VelocityBurstExecutor implements FraudScenarioExecutor<VelocityBurstConfig> {
    private final TransactionEventGenerator eventGenerator;
    private final BigDecimal minAmount;
    private final BigDecimal maxAmount;
    private final SimulatorAccountRegistry simulatorAccountRegistry;

    public VelocityBurstExecutor(TransactionEventGenerator eventGenerator, @Value("${SIMULATOR_MIN_AMOUNT}") BigDecimal minAmount, @Value("${SIMULATOR_MAX_AMOUNT}") BigDecimal maxAmount, SimulatorAccountRegistry simulatorAccountRegistry) {
        this.eventGenerator = eventGenerator;
        this.minAmount = minAmount;
        this.maxAmount = maxAmount;
        this.simulatorAccountRegistry = simulatorAccountRegistry;
    }

    @Override
    public List<TransactionEvent> generateTransactionEvents(VelocityBurstConfig scenario) {
        if (scenario == null || scenario.transactionCount() == null || scenario.intervalBetweenTransactionsMs() == null) {
            throw new BadRequestException("Invalid velocity burst configuration");
        }
        if (scenario.transactionCount() <= 0 || scenario.intervalBetweenTransactionsMs() <= 0) {
            throw new BadRequestException("Invalid velocity burst configuration");
        }
        Instant startedAt = Instant.now();
        List<TransactionEvent> events = new ArrayList<>(scenario.transactionCount());
        List<Integer> eligibleRecipients = simulatorAccountRegistry.getEligibleRecipients(scenario.sourceAccountId());
        long minCents = minAmount.movePointRight(2)
                                 .longValueExact();
        long maxCents = maxAmount.movePointRight(2)
                                 .longValueExact();
        for (int i = 0; i < scenario.transactionCount(); i++) {
            Instant transactionTimestamp = startedAt.plusMillis((long) i * scenario.intervalBetweenTransactionsMs());
            int randomIndex = ThreadLocalRandom.current()
                                               .nextInt(eligibleRecipients.size());
            Integer randomRecipientId = eligibleRecipients.get(randomIndex);
            long randomAmount = ThreadLocalRandom.current()
                                                 .nextLong(minCents, maxCents + 1);
            BigDecimal newAmount = BigDecimal.valueOf(randomAmount, 2);
            TransactionEventRequest request = new TransactionEventRequest(null, null, scenario.sourceAccountId(), randomRecipientId, newAmount, null, transactionTimestamp, null, null, null);
            TransactionEvent event = eventGenerator.generateEvent(request);
            events.add(event);
        }
        return events;
    }

    @Override
    public Class<VelocityBurstConfig> getConfigurationType() {
        return VelocityBurstConfig.class;
    }
}
