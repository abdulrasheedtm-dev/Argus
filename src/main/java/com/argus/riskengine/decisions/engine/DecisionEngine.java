package com.argus.riskengine.decisions.engine;

import com.argus.riskengine.common.enums.AlertSeverity;
import com.argus.riskengine.decisions.engine.model.EngineResult;
import com.argus.riskengine.decisions.model.DecisionOutcome;
import com.argus.riskengine.decisions.model.DecisionRequest;
import com.argus.riskengine.decisions.model.DecisionRuleResultRequest;
import com.argus.riskengine.risk.RiskExecutor;
import com.argus.riskengine.risk.RiskExecutorRegistry;
import com.argus.riskengine.risk.model.*;
import com.argus.riskengine.simulator.model.TransactionEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.function.Function;

@Component
@Slf4j
public class DecisionEngine {
    private final RiskExecutorRegistry riskExecutorRegistry;
    private final ObjectMapper objectMapper;
    private final int reviewThreshold;
    private final int blockThreshold;
    private final long defaultWindowSeconds;
    private final long maxWindowSeconds;

    public DecisionEngine(RiskExecutorRegistry riskExecutorRegistry, ObjectMapper objectMapper, @Value("${argus.decision.review-threshold}") int reviewThreshold, @Value("${argus.decision.block-threshold}") int blockThreshold, @Value("${argus.decision.default-window-seconds}") long defaultWindowSeconds, @Value("${argus.decision.max-window-seconds}") long maxWindowSeconds) {
        if (riskExecutorRegistry == null || objectMapper == null || reviewThreshold <= 0 || blockThreshold <= reviewThreshold || blockThreshold > 100 || defaultWindowSeconds <= 0 || maxWindowSeconds <= 0 || defaultWindowSeconds > maxWindowSeconds) {
            throw new IllegalStateException("Invalid decision engine configuration");
        }
        this.riskExecutorRegistry = riskExecutorRegistry;
        this.objectMapper = objectMapper;
        this.reviewThreshold = reviewThreshold;
        this.blockThreshold = blockThreshold;
        this.defaultWindowSeconds = defaultWindowSeconds;
        this.maxWindowSeconds = maxWindowSeconds;
    }


    public EngineResult evaluate(TransactionEvent event, List<RuleVersionSnapshot> ruleVersionSnapshotList, Function<Long, RiskEvaluationContext> contextProvider) {
        if (event == null || ruleVersionSnapshotList == null || ruleVersionSnapshotList.isEmpty() || contextProvider == null) {
            throw new IllegalArgumentException("Invalid engine configuration");
        }
        int resolvedRuleCount = 0;
        List<RiskSignal> riskSignals = new ArrayList<>();
        List<DecisionRuleResultRequest> ruleResultRequests = new ArrayList<>();
        for (RuleVersionSnapshot versionSnapshot : ruleVersionSnapshotList) {
            if (versionSnapshot == null) {
                throw new IllegalArgumentException("Invalid engine rule configuration");
            }
            RiskSignalType signalType = null;
            try {
                signalType = RiskSignalType.valueOf(versionSnapshot.ruleCode());
            } catch (IllegalArgumentException ex) {
                log.warn("Invalid rule code identified: " + versionSnapshot.ruleCode(), ex);
                continue;
            }
            RiskExecutor executor = riskExecutorRegistry.getExecutor(signalType);
            long windowSeconds = 0;
            BigDecimal convertedSeconds;
            Object configuredWindowSeconds = versionSnapshot.configuration()
                                                            .parameters()
                                                            .get("windowSeconds");
            if (configuredWindowSeconds == null) {
                windowSeconds = defaultWindowSeconds;
            } else if (configuredWindowSeconds instanceof Number num) {
                try {
                    convertedSeconds = new BigDecimal(num.toString());
                    windowSeconds = convertedSeconds.longValueExact();
                    if (windowSeconds <= 0) {
                        throw new IllegalArgumentException("Invalid engine rule configuration");
                    }
                } catch (ArithmeticException | NumberFormatException ex) {
                    throw new IllegalArgumentException("Invalid engine rule configuration");
                }
            } else {
                throw new IllegalArgumentException("Invalid engine rule configuration");
            }
            long clamped = Math.max(1L, Math.min(windowSeconds, maxWindowSeconds));
            RiskEvaluationContext evaluationContext = contextProvider.apply(clamped);
            if (evaluationContext == null) {
                throw new IllegalArgumentException("Invalid engine configuration");
            }
            RiskSignal signal = executor.evaluate(evaluationContext, versionSnapshot);
            if (signal == null) {
                throw new IllegalStateException("Unexpected result from executor");
            }
            if (!signal.ruleCode()
                       .equals(versionSnapshot.ruleCode())) {
                throw new IllegalStateException("Unexpected result from executor");
            }
            if (!signal.ruleVersion()
                       .equals(versionSnapshot.version())) {
                throw new IllegalStateException("Unexpected result from executor");
            }
            if (!signal.signalType()
                       .equals(signalType)) {
                throw new IllegalStateException("Unexpected result from executor");
            }
            riskSignals.add(signal);
            resolvedRuleCount += 1;
            Map<String, Object> evaluationDetails = new HashMap<>();
            evaluationDetails.put("ruleCode", versionSnapshot.ruleCode());
            evaluationDetails.put("ruleVersion", versionSnapshot.version());
            evaluationDetails.put("triggered", signal.triggered());
            evaluationDetails.put("severity", signal.triggered() ? signal.severity()
                                                                         .name() : null);
            evaluationDetails.put("evidence", signal.evidence());
            JsonNode convertedEValuationDetails = objectMapper.valueToTree(evaluationDetails);
            DecisionRuleResultRequest request = new DecisionRuleResultRequest(versionSnapshot.id(), signal.triggered(), signal.contributionScore(), convertedEValuationDetails);
            ruleResultRequests.add(request);
        }
        if (resolvedRuleCount <= 0) {
            throw new IllegalStateException("Invalid rules configuration");
        }
        if (ruleResultRequests.size() != resolvedRuleCount) {
            throw new IllegalStateException("Unexpected result from executors");
        }
        List<RiskSignal> triggeredSignals = riskSignals.stream()
                                                       .filter(RiskSignal::triggered)
                                                       .toList();
        long receivedScore = 0;
        for (RiskSignal signal : triggeredSignals) {
            receivedScore += signal.contributionScore();
        }
        int cappedScore = Math.toIntExact(Math.max(0, Math.min(receivedScore, 100)));
        DecisionOutcome outcome;
        if (cappedScore < reviewThreshold) {
            outcome = DecisionOutcome.ALLOW;
        } else if (cappedScore < blockThreshold) {
            outcome = DecisionOutcome.REVIEW;
        } else {
            outcome = DecisionOutcome.BLOCK;
        }
        RiskSeverity highestSeverity = triggeredSignals.stream()
                                                       .map(RiskSignal::severity)
                                                       .max(Comparator.naturalOrder())
                                                       .orElse(null);

        AlertSeverity alertSeverity;
        if (highestSeverity != null) {
            if (outcome.equals(DecisionOutcome.ALLOW)) {
                alertSeverity = null;
            } else {
                alertSeverity = AlertSeverity.valueOf(highestSeverity.name());
            }
        } else if (outcome.equals(DecisionOutcome.REVIEW)) {
            alertSeverity = AlertSeverity.MEDIUM;
        } else if (outcome.equals(DecisionOutcome.BLOCK)) {
            alertSeverity = AlertSeverity.HIGH;
        } else {
            throw new IllegalArgumentException("Invalid value");
        }
        Map<String, Object> decisionReasons = new HashMap<>();
        List<String> ruleCodes = triggeredSignals.stream()
                                                 .map(riskSignal -> riskSignal.ruleCode())
                                                 .toList();
        decisionReasons.put("riskScore", cappedScore);
        decisionReasons.put("reviewThreshold", reviewThreshold);
        decisionReasons.put("blockThreshold", blockThreshold);
        decisionReasons.put("triggeredRules", ruleCodes);
        decisionReasons.put("highestSeverity", highestSeverity != null ? highestSeverity.name() : null);
        JsonNode convertedDecisionReasons = objectMapper.valueToTree(decisionReasons);
        DecisionRequest request = new DecisionRequest(event.sourceSystem(), event.transactionId(), event.accountId()
                                                                                                        .toString(), event.recipientId()
                                                                                                                          .toString(), event.amount(), event.currency(), event.timestamp(), cappedScore, outcome, convertedDecisionReasons);
        return new EngineResult(request, ruleResultRequests, outcome, cappedScore, alertSeverity);
    }
}
