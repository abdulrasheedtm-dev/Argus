package com.argus.riskengine.simulator.service;

import com.argus.riskengine.common.enums.ActualOutcome;
import com.argus.riskengine.simulator.labelstore.SimulatorLabelStore;
import com.argus.riskengine.simulator.model.TransactionEvent;
import com.argus.riskengine.simulator.model.TransactionEventRequest;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.kafka.support.SendResult;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadLocalRandom;

@Service
@Slf4j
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
    private final SimulatorLabelStore simulatorLabelStore;
    private volatile boolean running;
    private ScheduledFuture<?> scheduledFuture;

    public NormalTrafficService(KafkaPublisher kafkaPublisher, @Qualifier("normalTrafficTaskScheduler") ThreadPoolTaskScheduler threadPoolTaskScheduler, SimulatorAccountRegistry accountRegistry, TransactionEventGenerator eventGenerator, @Value("${SIMULATOR_MIN_AMOUNT}") BigDecimal minAmount, @Value("${SIMULATOR_MAX_AMOUNT}") BigDecimal maxAmount, @Value("${ARGUS_SIMULATOR_NORMAL_MIN_INTERVAL_MS}") long argusNormalMinIntervalMs, @Value("${ARGUS_SIMULATOR_NORMAL_MAX_INTERVAL_MS}") long argusNormalMaxIntervalMs, SimulatorLabelStore simulatorLabelStore) {
        this.kafkaPublisher = kafkaPublisher;
        this.threadPoolTaskScheduler = threadPoolTaskScheduler;
        this.accountRegistry = accountRegistry;
        this.eventGenerator = eventGenerator;
        this.minAmount = minAmount;
        this.maxAmount = maxAmount;
        this.argusNormalMinIntervalMs = argusNormalMinIntervalMs;
        this.argusNormalMaxIntervalMs = argusNormalMaxIntervalMs;
        this.simulatorLabelStore = simulatorLabelStore;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void initializeNormalTraffic() {
        Set<Integer> accounts = accountRegistry.getAllAccountIds();
        if (accounts == null || accounts.isEmpty()) {
            throw new IllegalArgumentException("Empty registry");
        }
        synchronized (trafficLock) {
            if (running) {
                return;
            }
            running = true;
            long interval = ThreadLocalRandom.current()
                                             .nextLong(argusNormalMinIntervalMs, argusNormalMaxIntervalMs + 1);
            scheduledFuture = threadPoolTaskScheduler.schedule(this::generateAndPublish, Instant.now()
                                                                                                .plusMillis(interval));
        }
    }

    private void generateAndPublish() {
        CompletableFuture<SendResult<String, TransactionEvent>> eventPublish;
        TransactionEvent event;
        try {
            synchronized (trafficLock) {
                if (!running) {
                    return;
                }
                List<Integer> accountIds = List.copyOf(accountRegistry.getAllAccountIds());
                int senderIndex = ThreadLocalRandom.current()
                                                   .nextInt(accountIds.size());
                int randomSenderId = accountIds.get(senderIndex);
                List<Integer> eligibleRecipients = accountRegistry.getEligibleRecipients(randomSenderId);
                int receiverIndex = ThreadLocalRandom.current()
                                                     .nextInt(eligibleRecipients.size());
                int randomReceiver = eligibleRecipients.get(receiverIndex);
                long randomAmount = ThreadLocalRandom.current()
                                                     .nextLong(minAmount.longValueExact(), maxAmount.longValueExact() + 1);
                BigDecimal transformedRandomAmount = BigDecimal.valueOf(randomAmount);
                TransactionEventRequest request = new TransactionEventRequest(null, null, randomSenderId, randomReceiver, transformedRandomAmount, null, null, null, null, null);
                event = eventGenerator.generateEvent(request);
                simulatorLabelStore.storeLabel(event.transactionId(), ActualOutcome.LEGITIMATE);
                eventPublish = kafkaPublisher.publishEvent(event);
            }
            eventPublish.whenComplete((result, exception) -> {
                if (exception != null) {
                    log.error("Normal traffic publication failed:", exception);
                } else {
                    log.info("Normal traffic publication acknowledged: {}", event.transactionId());
                }
                scheduleNext();
            });
        } catch (Exception ex) {
            log.error("Normal traffic publishing failed:", ex);
            scheduleNext();
        }
    }

    private void scheduleNext() {
        synchronized (trafficLock) {
            if (!running) {
                return;
            }
            long interval = ThreadLocalRandom.current()
                                             .nextLong(argusNormalMinIntervalMs, argusNormalMaxIntervalMs + 1);
            scheduledFuture = threadPoolTaskScheduler.schedule(this::generateAndPublish, Instant.now()
                                                                                                .plusMillis(interval));
        }
    }

    @PreDestroy
    public void initiateShutdown() {
        synchronized (trafficLock) {
            running = false;
            if (scheduledFuture != null) {
                scheduledFuture.cancel(false);
                scheduledFuture = null;
            }
        }
    }
}
