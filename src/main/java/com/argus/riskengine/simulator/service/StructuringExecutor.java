package com.argus.riskengine.simulator.service;

import com.argus.riskengine.common.exception.BadRequestException;
import com.argus.riskengine.common.exception.RuleNotFoundException;
import com.argus.riskengine.risk.RiskExecutorSupport;
import com.argus.riskengine.risk.model.RuleVersionSnapshot;
import com.argus.riskengine.rules.service.RuleManagementService;
import com.argus.riskengine.simulator.model.StructuringConfig;
import com.argus.riskengine.simulator.model.TransactionEvent;
import com.argus.riskengine.simulator.model.TransactionEventRequest;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class StructuringExecutor implements FraudScenarioExecutor<StructuringConfig> {
    private final TransactionEventGenerator eventGenerator;
    private final SimulatorAccountRegistry simulatorAccountRegistry;
    private final RuleManagementService ruleManagementService;

    public StructuringExecutor(TransactionEventGenerator eventGenerator, SimulatorAccountRegistry simulatorAccountRegistry, RuleManagementService ruleManagementService) {
        this.eventGenerator = eventGenerator;
        this.simulatorAccountRegistry = simulatorAccountRegistry;
        this.ruleManagementService = ruleManagementService;
    }

    @Override
    public List<TransactionEvent> generateTransactionEvents(StructuringConfig scenario) {
        if (scenario == null || scenario.transactionCount() == null || scenario.scenarioWindowMs() == null || scenario.targetCumulativeAmount() == null || scenario.recipientId() == null || scenario.sourceAccountId() == null || scenario.scenarioWindowMs() <= 0 || scenario.transactionCount() <= 0 || scenario.targetCumulativeAmount()
                                                                                                                                                                                                                                                                                                                   .signum() <= 0) {
            throw new BadRequestException("Invalid Structuring Configuration");
        }
        if (scenario.sourceAccountId()
                    .equals(scenario.recipientId())) {
            throw new BadRequestException("Invalid ID");
        }
        List<Integer> eligibleRecipients = simulatorAccountRegistry.getEligibleRecipients(scenario.sourceAccountId());
        if (!eligibleRecipients.contains(scenario.recipientId())) {
            throw new BadRequestException("Invalid ID");
        }
        RuleVersionSnapshot ruleVersionSnapshot = ruleManagementService.getActiveRules()
                                                                       .stream()
                                                                       .filter(rule -> "STRUCTURING".equals(rule.ruleCode()))
                                                                       .findFirst()
                                                                       .orElseThrow(() -> new RuleNotFoundException("No rule found"));
        BigDecimal lowerRange = RiskExecutorSupport.getDecimal(ruleVersionSnapshot.configuration()
                                                                                  .parameters(), "lowerLimit");
        BigDecimal upperRange = RiskExecutorSupport.getDecimal(ruleVersionSnapshot.configuration()
                                                                                  .parameters(), "upperLimit");
        long minCents = lowerRange.movePointRight(2)
                                  .longValueExact();
        long maxCents = upperRange.movePointRight(2)
                                  .longValueExact() - 1;
        long cumulativeCents;
        try {
            cumulativeCents = scenario.targetCumulativeAmount()
                                      .movePointRight(2)
                                      .longValueExact();
        } catch (ArithmeticException ex) {
            throw new BadRequestException("Invalid Amount Configuration");
        }
        long minimumTotal;
        long maximumTotal;
        try {
            minimumTotal = Math.multiplyExact(minCents, scenario.transactionCount());
            maximumTotal = Math.multiplyExact(maxCents, scenario.transactionCount());
        } catch (ArithmeticException ex) {
            throw new BadRequestException("Invalid Amount Configuration");
        }
        if (cumulativeCents < minimumTotal || cumulativeCents > maximumTotal) {
            throw new BadRequestException("Invalid Amount Configuration");
        }
        List<Long> transactionAmount = new ArrayList<>(scenario.transactionCount());
        for (int j = 0; j < scenario.transactionCount(); j++) {
            transactionAmount.add(minCents);
        }
        long remainingCents = Math.subtractExact(cumulativeCents, minimumTotal);
        long futureCapacity;
        for (int k = 0; k < scenario.transactionCount() - 1; k++) {
            try {
                futureCapacity = Math.multiplyExact(maxCents - minCents, scenario.transactionCount() - k - 1);
            } catch (ArithmeticException ex) {
                throw new BadRequestException("Invalid Amount Configuration");
            }
            long availableCapacity = maxCents - transactionAmount.get(k);
            long minimumExtra = Math.max(0, remainingCents - futureCapacity);
            long maximumExtra = Math.min(availableCapacity, remainingCents);
            long randomAmount = ThreadLocalRandom.current()
                                                 .nextLong(minimumExtra, maximumExtra + 1);
            transactionAmount.set(k, transactionAmount.get(k) + randomAmount);
            remainingCents -= randomAmount;
        }
        int lastIndex = scenario.transactionCount() - 1;
        transactionAmount.set(lastIndex, transactionAmount.get(lastIndex) + remainingCents);
        Instant startedAt = Instant.now();
        List<TransactionEvent> events = new ArrayList<>(scenario.transactionCount());
        long offsetTime;
        for (int i = 0; i < scenario.transactionCount(); i++) {
            try {
                offsetTime = Math.multiplyExact(scenario.scenarioWindowMs(), (long) i) / scenario.transactionCount();
            } catch (ArithmeticException ex) {
                throw new BadRequestException("Invalid Scenario Configuration");
            }
            Instant transactionTimestamp = startedAt.plusMillis(offsetTime);
            BigDecimal newAmount = BigDecimal.valueOf(transactionAmount.get(i), 2);
            TransactionEventRequest request = new TransactionEventRequest(null, null, scenario.sourceAccountId(), scenario.recipientId(), newAmount, null, transactionTimestamp, null, null, null);
            TransactionEvent event = eventGenerator.generateEvent(request);
            events.add(event);
        }
        return events;
    }

    @Override
    public Class<StructuringConfig> getConfigurationType() {
        return StructuringConfig.class;
    }
}
