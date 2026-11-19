package com.argus.riskengine.simulator.service;

import com.argus.riskengine.simulator.model.TransactionEventRequest;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class NormalTrafficService {

    private final KafkaPublisher kafkaPublisher;
    private final ThreadPoolTaskScheduler threadPoolTaskScheduler;
    private final SimulatorAccountRegistry accountRegistry;
    private final TransactionEventGenerator eventGenerator;
    private final BigDecimal minAmount;
    private final BigDecimal maxAmount;
    private final Object trafficLock = new Object();
    private final long argusNormalMinIntervalMs;
    private final long argusNormalMaxIntervalMs;
    private volatile boolean running;
    private ScheduledFuture<?> scheduledFuture;

    public NormalTrafficService(KafkaPublisher kafkaPublisher, @Qualifier("normalTrafficTaskScheduler") ThreadPoolTaskScheduler threadPoolTaskScheduler, SimulatorAccountRegistry accountRegistry, TransactionEventGenerator eventGenerator, @Value("${SIMULATOR_MIN_AMOUNT}") BigDecimal minAmount, @Value("${SIMULATOR_MAX_AMOUNT}") BigDecimal maxAmount, @Value("${ARGUS_SIMULATOR_NORMAL_MIN_INTERVAL_MS}") long argusNormalMinIntervalMs, @Value("${ARGUS_SIMULATOR_NORMAL_MAX_INTERVAL_MS}") long argusNormalMaxIntervalMs) {
        this.kafkaPublisher = kafkaPublisher;
        this.threadPoolTaskScheduler = threadPoolTaskScheduler;
        this.accountRegistry = accountRegistry;
        this.eventGenerator = eventGenerator;
        this.minAmount = minAmount;
        this.maxAmount = maxAmount;
        this.argusNormalMinIntervalMs = argusNormalMinIntervalMs;
        this.argusNormalMaxIntervalMs = argusNormalMaxIntervalMs;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void initializeNormalTraffic() {
        Set<Integer> accounts = accountRegistry.getAllAccountIds();
        if (accounts == null || accounts.isEmpty()) {
            throw new IllegalArgumentException("Empty registry");
        }
        synchronized (trafficLock) {
            running = true;
            long interval = ThreadLocalRandom.current()
                                             .nextLong(argusNormalMinIntervalMs, argusNormalMaxIntervalMs + 1);
            scheduledFuture = threadPoolTaskScheduler.schedule(this::generateAndPublish, Instant.now()
                                                                                                .plusMillis(interval));
        }
    }
}
