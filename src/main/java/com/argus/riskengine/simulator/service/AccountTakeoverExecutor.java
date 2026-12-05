package com.argus.riskengine.simulator.service;

import com.argus.riskengine.common.exception.BadRequestException;
import com.argus.riskengine.simulator.model.AccountProfile;
import com.argus.riskengine.simulator.model.AccountTakeoverConfig;
import com.argus.riskengine.simulator.model.TransactionEvent;
import com.argus.riskengine.simulator.model.TransactionEventRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

@Service
public class AccountTakeoverExecutor implements FraudScenarioExecutor<AccountTakeoverConfig> {
    private static final Pattern IP4_REGEX = Pattern.compile("^(25[0-5]|2[0-4][0-9]|1[0-9]{2}|[1-9]?[0-9])(\\.(25[0-5]|2[0-4][0-9]|1[0-9]{2}|[1-9]?[0-9])){3}$");
    private final TransactionEventGenerator eventGenerator;
    private final BigDecimal minAmount;
    private final BigDecimal maxAmount;
    private final SimulatorAccountRegistry simulatorAccountRegistry;
    private final AccountProfileRegistry registry;

    public AccountTakeoverExecutor(TransactionEventGenerator eventGenerator, @Value("${SIMULATOR_MIN_AMOUNT}") BigDecimal minAmount, @Value("${SIMULATOR_FRAUD_MAX_AMOUNT}") BigDecimal maxAmount, SimulatorAccountRegistry simulatorAccountRegistry, AccountProfileRegistry registry) {
        this.eventGenerator = eventGenerator;
        this.minAmount = minAmount;
        this.maxAmount = maxAmount;
        this.simulatorAccountRegistry = simulatorAccountRegistry;
        this.registry = registry;
    }

    @Override
    public List<TransactionEvent> generateTransactionEvents(AccountTakeoverConfig scenario) {
        if (scenario == null || scenario.accountId() == null || scenario.transactionCount() == null || scenario.transactionAmount() == null || scenario.deviceId() == null || scenario.ipAddress() == null || scenario.transactionAmount()
                                                                                                                                                                                                                      .signum() <= 0 || scenario.transactionAmount()
                                                                                                                                                                                                                                                .compareTo(minAmount) < 0 || scenario.transactionAmount()
                                                                                                                                                                                                                                                                                     .compareTo(maxAmount) > 0 || scenario.transactionCount() <= 0 || scenario.deviceId() <= 0 || !IP4_REGEX.matcher(scenario.ipAddress()
                                                                                                                                                                                                                                                                                                                                                                                                             .trim())
                                                                                                                                                                                                                                                                                                                                                                                            .matches() || scenario.transactionAmount()
                                                                                                                                                                                                                                                                                                                                                                                                                  .scale() > 2) {
            throw new BadRequestException("Invalid Account Takeover Configuration");
        }
        String ipAddress = scenario.ipAddress()
                                   .trim();
        List<Integer> eligibleRecipients = simulatorAccountRegistry.getEligibleRecipients(scenario.accountId());
        AccountProfile sourceAccount = registry.getOrCreateProfile(scenario.accountId());
        if (sourceAccount.normalDeviceId()
                         .equals(scenario.deviceId()) || sourceAccount.normalIpAddress()
                                                                      .equals(ipAddress)) {
            throw new BadRequestException("Invalid IP and Device ID");
        }
        List<TransactionEvent> events = new ArrayList<>(scenario.transactionCount());
        Instant startedAt = Instant.now();
        for (int i = 0; i < scenario.transactionCount(); i++) {
            int randomIndex = ThreadLocalRandom.current()
                                               .nextInt(eligibleRecipients.size());
            Instant transactionTimestamp = startedAt.plusMillis((long) i * 3000);
            Integer randomRecipientId = eligibleRecipients.get(randomIndex);
            TransactionEventRequest request = new TransactionEventRequest(null, null, scenario.accountId(), randomRecipientId, scenario.transactionAmount(), null, transactionTimestamp, scenario.deviceId(), ipAddress, null);
            TransactionEvent event = eventGenerator.generateEvent(request);
            events.add(event);
        }
        return events;
    }

    @Override
    public Class<AccountTakeoverConfig> getConfigurationType() {
        return AccountTakeoverConfig.class;
    }
}
