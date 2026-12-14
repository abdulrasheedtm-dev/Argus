package com.argus.riskengine.ingestion.service;

import com.argus.riskengine.activity.AccountActivitySnapshot;
import com.argus.riskengine.activity.AccountActivityTracker;
import com.argus.riskengine.activity.AccountRelationshipSnapshot;
import com.argus.riskengine.activity.AccountSecurityActivitySnapshot;
import com.argus.riskengine.alerts.dto.AlertRequest;
import com.argus.riskengine.alerts.model.TransactionDecisionNotification;
import com.argus.riskengine.alerts.service.AlertService;
import com.argus.riskengine.alerts.service.NotificationService;
import com.argus.riskengine.common.enums.ActualOutcome;
import com.argus.riskengine.common.enums.DecisionType;
import com.argus.riskengine.common.enums.UserRole;
import com.argus.riskengine.common.exception.DuplicateTransactionException;
import com.argus.riskengine.common.exception.UserNotFoundException;
import com.argus.riskengine.decisions.dto.DecisionResponse;
import com.argus.riskengine.decisions.engine.DecisionEngine;
import com.argus.riskengine.decisions.engine.model.EngineResult;
import com.argus.riskengine.decisions.model.DecisionRuleResultRequest;
import com.argus.riskengine.decisions.service.DecisionService;
import com.argus.riskengine.groundtruth.dto.GroundTruthCreateRequest;
import com.argus.riskengine.groundtruth.dto.GroundTruthResponse;
import com.argus.riskengine.groundtruth.service.GroundTruthService;
import com.argus.riskengine.risk.model.RiskEvaluationContext;
import com.argus.riskengine.risk.model.RuleVersionSnapshot;
import com.argus.riskengine.rules.service.RuleManagementService;
import com.argus.riskengine.simulator.labelstore.SimulatorLabelStore;
import com.argus.riskengine.simulator.model.TransactionEvent;
import com.argus.riskengine.users.model.UserEntity;
import com.argus.riskengine.users.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Slf4j
public class TransactionProcessingService {
    private final AccountActivityTracker accountActivityTracker;
    private final RuleManagementService ruleManagementService;
    private final DecisionEngine decisionEngine;
    private final DecisionService decisionService;
    private final AlertService alertService;
    private final NotificationService notificationService;
    private final SimulatorLabelStore simulatorLabelStore;
    private final UserRepository userRepository;
    private final GroundTruthService groundTruthService;

    public TransactionProcessingService(AccountActivityTracker accountActivityTracker, RuleManagementService ruleManagementService, DecisionEngine decisionEngine, DecisionService decisionService, AlertService alertService, NotificationService notificationService, SimulatorLabelStore simulatorLabelStore, UserRepository userRepository, GroundTruthService groundTruthService) {
        this.accountActivityTracker = accountActivityTracker;
        this.ruleManagementService = ruleManagementService;
        this.decisionEngine = decisionEngine;
        this.decisionService = decisionService;
        this.alertService = alertService;
        this.notificationService = notificationService;
        this.simulatorLabelStore = simulatorLabelStore;
        this.userRepository = userRepository;
        this.groundTruthService = groundTruthService;
    }

    public void orchestrateDownstream(TransactionEvent event) {
        if (event == null || !StringUtils.hasText(event.transactionId()) || event.recipientId() == null || event.recipientId() <= 0 || event.accountId() == null || event.accountId() <= 0 || event.amount() == null || event.amount()
                                                                                                                                                                                                                             .signum() <= 0 || event.timestamp() == null || !StringUtils.hasText(event.sourceSystem()) || !StringUtils.hasText(event.currency()) || event.accountId()
                                                                                                                                                                                                                                                                                                                                                                         .equals(event.recipientId()) || !event.currency()
                                                                                                                                                                                                                                                                                                                                                                                                               .equals("INR") || !StringUtils.hasText(event.ipAddress()) || event.deviceId() == null || event.deviceId() <= 0) {
            throw new IllegalArgumentException("Invalid transaction event");
        }
        try {
            accountActivityTracker.record(event);
        } catch (DuplicateTransactionException ex) {
            log.warn("Duplicate transaction found with ID:" + event.transactionId(), ex);
        }
        List<RuleVersionSnapshot> ruleVersionSnapshotList = ruleManagementService.getActiveRules();
        EngineResult engineResult = decisionEngine.evaluate(event, ruleVersionSnapshotList, window -> {
            Instant to = event.timestamp()
                              .isBefore(Instant.now()) ? event.timestamp() : Instant.now();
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
        List<String> triggeredRules = new ArrayList<>();
        Object rules = response.decisionReasons()
                               .get("triggeredRules");
        try {
            if (rules instanceof List<?> list) {
                for (Object rule : list) {
                    if (rule instanceof String s) {
                        triggeredRules.add(s);
                    } else {
                        throw new IllegalStateException("Unexpected response from the engine");
                    }
                }
            } else {
                throw new IllegalStateException("Unexpected response from the engine");
            }
            TransactionDecisionNotification transactionDecisionNotification = new TransactionDecisionNotification(response.transactionId(), response.id(), DecisionType.valueOf(response.decision()
                                                                                                                                                                                        .toString()), response.senderId(), response.receiverId(), response.amount(), new BigDecimal(response.riskScore()), triggeredRules, response.transactionTimestamp());
            notificationService.publishDecision(transactionDecisionNotification);
        } catch (Exception e) {
            log.warn("Notification failed for transaction ID:" + event.transactionId(), e);
        }
        Optional<ActualOutcome> outcome = simulatorLabelStore.getByTransactionId(event.transactionId());
        Integer userId = null;
        try {
            if (outcome.isPresent()) {
                if (userId == null) {
                    UserEntity user = userRepository.findFirstByRoleOrderByIdAsc(UserRole.ADMIN)
                                                    .orElseThrow(() -> new UserNotFoundException("No user with role admin found"));
                    userId = user.getId();
                }
                GroundTruthCreateRequest groundTruthCreateRequest = new GroundTruthCreateRequest(response.id(), outcome.get(), "SIMULATOR", "Automated ground truth by ARGUS");
                GroundTruthResponse groundTruthResponse = groundTruthService.createGroundTruth(groundTruthCreateRequest, userId);
                if (groundTruthResponse != null) {
                    simulatorLabelStore.deleteByTransactionId(event.transactionId());
                }
            }
        } catch (Exception ex) {
            log.warn("Exception occurred while registering ground truth for transaction ID" + event.transactionId(), ex);
        }
    }
}
