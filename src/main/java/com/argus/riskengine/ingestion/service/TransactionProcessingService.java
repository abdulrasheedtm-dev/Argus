package com.argus.riskengine.ingestion.service;

import com.argus.riskengine.activity.AccountActivitySnapshot;
import com.argus.riskengine.activity.AccountActivityTracker;
import com.argus.riskengine.activity.AccountRelationshipSnapshot;
import com.argus.riskengine.activity.AccountSecurityActivitySnapshot;
import com.argus.riskengine.alerts.dto.AlertRequest;
import com.argus.riskengine.alerts.model.TransactionDecisionNotification;
import com.argus.riskengine.alerts.service.AlertService;
import com.argus.riskengine.alerts.service.NotificationService;
import com.argus.riskengine.common.enums.DecisionType;
import com.argus.riskengine.decisions.dto.DecisionResponse;
import com.argus.riskengine.decisions.engine.DecisionEngine;
import com.argus.riskengine.decisions.engine.model.EngineResult;
import com.argus.riskengine.decisions.model.DecisionRuleResultRequest;
import com.argus.riskengine.decisions.service.DecisionService;
import com.argus.riskengine.risk.model.RiskEvaluationContext;
import com.argus.riskengine.risk.model.RuleVersionSnapshot;
import com.argus.riskengine.rules.service.RuleManagementService;
import com.argus.riskengine.simulator.model.TransactionEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class TransactionProcessingService {
    private final AccountActivityTracker accountActivityTracker;
    private final RuleManagementService ruleManagementService;
    private final DecisionEngine decisionEngine;
    private final DecisionService decisionService;
    private final AlertService alertService;
    private final NotificationService notificationService;

    public TransactionProcessingService(AccountActivityTracker accountActivityTracker, RuleManagementService ruleManagementService, DecisionEngine decisionEngine, DecisionService decisionService, AlertService alertService, NotificationService notificationService) {
        this.accountActivityTracker = accountActivityTracker;
        this.ruleManagementService = ruleManagementService;
        this.decisionEngine = decisionEngine;
        this.decisionService = decisionService;
        this.alertService = alertService;
        this.notificationService = notificationService;
    }

    public void orchestrateDownstream(TransactionEvent event) {
        if (event == null || !StringUtils.hasText(event.transactionId()) || event.recipientId() == null || event.recipientId() <= 0 || event.accountId() == null || event.accountId() <= 0 || event.amount() == null || event.amount()
                                                                                                                                                                                                                             .signum() <= 0 || event.timestamp() == null || !StringUtils.hasText(event.sourceSystem()) || !StringUtils.hasText(event.currency()) || event.accountId()
                                                                                                                                                                                                                                                                                                                                                                         .equals(event.recipientId()) || !event.currency()
                                                                                                                                                                                                                                                                                                                                                                                                               .equals("INR") || !StringUtils.hasText(event.ipAddress()) || event.deviceId() == null || event.deviceId() <= 0) {
            throw new IllegalArgumentException("Invalid transaction event");
        }
        accountActivityTracker.record(event);
        List<RuleVersionSnapshot> ruleVersionSnapshotList = ruleManagementService.getActiveRules();
        EngineResult engineResult = decisionEngine.evaluate(event, ruleVersionSnapshotList, window -> {
            Instant to = event.timestamp();
            Instant from = to.minusSeconds(window);
            AccountActivitySnapshot accountActivitySnapshot = accountActivityTracker.getActivity(event.accountId(), from, to);
            AccountRelationshipSnapshot accountRelationshipSnapshot = accountActivityTracker.getRelationshipActivity(event.accountId(), event.recipientId(), from, to);
            AccountSecurityActivitySnapshot accountSecurityActivitySnapshot = accountActivityTracker.getSecurityActivity(event.accountId(), from, to);
            AccountActivitySnapshot recipientActivity = accountActivityTracker.getActivity(event.recipientId(), from, to);
            return new RiskEvaluationContext(event, accountActivitySnapshot, accountRelationshipSnapshot, accountSecurityActivitySnapshot, recipientActivity);
        });
        List<DecisionRuleResultRequest> decisionRuleResultRequests = engineResult.ruleResultRequestList();
        DecisionResponse response = decisionService.persistDecision(engineResult.request(), decisionRuleResultRequests);
        if (engineResult.alertSeverity() != null) {
            AlertRequest alertRequest = new AlertRequest(response.id(), engineResult.alertSeverity());
            alertService.createAlert(alertRequest);
        }
        JsonNode triggeredRules = engineResult.request()
                                              .decisionReasons()
                                              .path("triggeredRules");
        try {
            List<String> rules = new ArrayList<>();
            if (triggeredRules.isArray()) {
                for (JsonNode rule : triggeredRules) {
                    if (!rule.isNull() && rule.isString()) {
                        rules.add(rule.asString());
                    } else {
                        throw new IllegalStateException("Unexpected response from the engine");
                    }
                }
            } else {
                throw new IllegalStateException("Unexpected response from the engine");
            }
            TransactionDecisionNotification transactionDecisionNotification = new TransactionDecisionNotification(response.transactionId(), response.id(), DecisionType.valueOf(response.decision()
                                                                                                                                                                                        .toString()), new BigDecimal(response.riskScore()), rules, engineResult.request()
                                                                                                                                                                                                                                                               .transactionTimestamp());
            notificationService.publishDecision(transactionDecisionNotification);
        } catch (Exception e) {
            log.warn("Notification failed for transaction ID:" + event.transactionId(), e);
        }

    }
}
