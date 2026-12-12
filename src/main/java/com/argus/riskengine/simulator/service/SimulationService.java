package com.argus.riskengine.simulator.service;

import com.argus.riskengine.common.enums.ActualOutcome;
import com.argus.riskengine.common.exception.BadRequestException;
import com.argus.riskengine.common.exception.ServiceUnavailableException;
import com.argus.riskengine.simulator.labelstore.SimulatorLabelStore;
import com.argus.riskengine.simulator.model.FraudScenarioConfiguration;
import com.argus.riskengine.simulator.model.SimulationStatus;
import com.argus.riskengine.simulator.model.TransactionEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.kafka.support.SendResult;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ScheduledFuture;


@Service
@Slf4j
public class SimulationService {
    private final SimulationState simulationState;
    private final ScenarioExecutorRegistry executorRegistry;
    private final KafkaPublisher kafkaPublisher;
    private final ThreadPoolTaskExecutor threadPoolTaskExecutor;
    private final ThreadPoolTaskScheduler threadPoolTaskScheduler;
    private final Object simulationLock = new Object();
    private final SimulatorLabelStore simulatorLabelStore;
    private ScheduledFuture<?> scheduledFuture;

    public SimulationService(SimulationState simulationState, ScenarioExecutorRegistry executorRegistry, KafkaPublisher kafkaPublisher, @Qualifier("simulatorTaskExecutor") ThreadPoolTaskExecutor threadPoolTaskExecutor, @Qualifier("simulatorTaskScheduler") ThreadPoolTaskScheduler threadPoolTaskScheduler, SimulatorLabelStore simulatorLabelStore) {
        this.kafkaPublisher = kafkaPublisher;
        this.simulationState = simulationState;
        this.executorRegistry = executorRegistry;
        this.threadPoolTaskExecutor = threadPoolTaskExecutor;
        this.threadPoolTaskScheduler = threadPoolTaskScheduler;
        this.simulatorLabelStore = simulatorLabelStore;
    }

    public void startSimulation(FraudScenarioConfiguration scenarioConfiguration) {
        if (scenarioConfiguration == null) {
            throw new BadRequestException("Invalid Scenario Configuration");
        }
        List<TransactionEvent> generatedEvents = null;
        synchronized (simulationLock) {
            simulationState.reset();
            boolean started = simulationState.tryStart();
            if (!started) {
                throw new BadRequestException("The Simulator Is Currently Running. Please Try Again Later");
            }
            try {
                generatedEvents = executorRegistry.executeScenario(scenarioConfiguration);
                if (generatedEvents == null || generatedEvents.isEmpty()) {
                    throw new BadRequestException("Invalid event generation");
                }
                if (generatedEvents.size() > 100) {
                    throw new BadRequestException("A simulation cannot contain more than 100 events");
                }
                Set<String> transactionId = new HashSet<>();
                for (TransactionEvent transactionEvent : generatedEvents) {
                    if (transactionEvent.transactionId() == null || !StringUtils.hasText(transactionEvent.transactionId()) || transactionEvent.timestamp() == null) {
                        throw new IllegalStateException("Unexpected result from generator");
                    }
                    if (!transactionId.add(transactionEvent.transactionId()
                                                           .trim())) {
                        throw new IllegalStateException("Duplicate events");
                    }
                }
            } catch (Exception ex) {
                simulationState.releaseAfterSubmissionFailure();
                throw ex;
            }
        }
        try {
            List<TransactionEvent> finalGeneratedEvents = generatedEvents;
            threadPoolTaskExecutor.execute(() -> {
                try {
                    Instant simulationStartTime = Instant.now();
                    publishEvent(finalGeneratedEvents.getFirst(), 0, finalGeneratedEvents, simulationStartTime);
                } catch (Exception ex) {
                    simulationState.markFailed();
                    log.error("Simulation Worker Failed", ex);
                }
            });
        } catch (TaskRejectedException ex) {
            simulationState.releaseAfterSubmissionFailure();
            throw new ServiceUnavailableException("The Simulator is Currently Busy. Please Try Again Later");
        }
    }

    private void publishEvent(TransactionEvent event, int currentIndex, List<TransactionEvent> generatedEvents, Instant simulationStartTime) {
        try {
            CompletableFuture<SendResult<String, TransactionEvent>> publishedEvent;
            synchronized (simulationLock) {
                if (simulationState.getStatus() != SimulationStatus.RUNNING) {
                    return;
                }
                simulatorLabelStore.storeLabel(event.transactionId(), ActualOutcome.FRAUD);
                publishedEvent = kafkaPublisher.publishEvent(event);
            }
            publishedEvent.whenComplete((result, exception) -> {
                if (exception != null) {
                    simulationState.markFailed();
                    log.error("Failed to publish transaction {}:", event.transactionId(), exception);
                } else {
                    log.info("Successfully published: {}", event.transactionId());
                    if (currentIndex == generatedEvents.size() - 1) {
                        synchronized (simulationLock) {
                            simulationState.markCompleted();
                        }
                    } else {
                        try {
                            int nextIndex = currentIndex + 1;
                            TransactionEvent nextEvent = generatedEvents.get(nextIndex);
                            long offset = Duration.between(generatedEvents.getFirst()
                                                                          .timestamp(), nextEvent.timestamp())
                                                  .toMillis();
                            Instant target = simulationStartTime.plusMillis(offset);
                            synchronized (simulationLock) {
                                if (simulationState.getStatus() != SimulationStatus.RUNNING) {
                                    return;
                                }
                                scheduledFuture = threadPoolTaskScheduler.schedule(() -> publishEvent(nextEvent, nextIndex, generatedEvents, simulationStartTime), target);
                            }
                        } catch (Exception e) {
                            simulationState.markFailed();
                            log.error("Scheduling Failed:", e);
                        }
                    }
                }
            });
        } catch (Exception e) {
            simulationState.markFailed();
            log.error("Publication Failed:", e);
        }
    }

    public void cancelSimulation() {
        synchronized (simulationLock) {
            boolean attemptingCancel = simulationState.markCancelled();
            if (attemptingCancel) {
                if (scheduledFuture != null) {
                    scheduledFuture.cancel(false);
                    scheduledFuture = null;
                }
            }
        }

    }

    public SimulationStatus getStatus() {
        return simulationState.getStatus();
    }
}
