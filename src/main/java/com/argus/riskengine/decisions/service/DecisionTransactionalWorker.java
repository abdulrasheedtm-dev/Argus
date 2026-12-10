package com.argus.riskengine.decisions.service;

import com.argus.riskengine.common.exception.RuleNotFoundException;
import com.argus.riskengine.decisions.dto.DecisionResponse;
import com.argus.riskengine.decisions.mapper.DecisionResponseMapper;
import com.argus.riskengine.decisions.model.DecisionEntity;
import com.argus.riskengine.decisions.model.DecisionRequest;
import com.argus.riskengine.decisions.model.DecisionRuleResultEntity;
import com.argus.riskengine.decisions.model.DecisionRuleResultRequest;
import com.argus.riskengine.decisions.repository.DecisionRepository;
import com.argus.riskengine.decisions.repository.DecisionRuleResultRepository;
import com.argus.riskengine.rules.model.RuleVersionEntity;
import com.argus.riskengine.rules.repository.RuleVersionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class DecisionTransactionalWorker {
    private final DecisionRepository decisionRepository;
    private final DecisionRuleResultRepository decisionRuleResultRepository;
    private final RuleVersionRepository ruleVersionRepository;
    private final DecisionResponseMapper responseMapper;

    public DecisionTransactionalWorker(DecisionRepository decisionRepository, DecisionRuleResultRepository decisionRuleResultRepository, RuleVersionRepository ruleVersionRepository, DecisionResponseMapper responseMapper) {
        this.decisionRepository = decisionRepository;
        this.decisionRuleResultRepository = decisionRuleResultRepository;
        this.ruleVersionRepository = ruleVersionRepository;
        this.responseMapper = responseMapper;
    }

    @Transactional
    public DecisionResponse createDecision(DecisionRequest request, List<DecisionRuleResultRequest> ruleResultRequests) {
        if (request == null || ruleResultRequests == null || ruleResultRequests.isEmpty()) {
            throw new IllegalArgumentException("Invalid create decision request");
        }
        DecisionEntity decision = decisionRepository.findBySourceSystemAndTransactionId(request.sourceSystem(), request.transactionId())
                                                    .orElse(null);
        if (decision != null) {
            return responseMapper.mapDecision(decision);
        }
        List<RuleVersionEntity> versionEntities = new ArrayList<>();
        Set<Integer> seenRuleId = new HashSet<>();
        for (DecisionRuleResultRequest request1 : ruleResultRequests) {
            if (request1 == null) {
                throw new IllegalArgumentException("Invalid request");
            }
            RuleVersionEntity entity = ruleVersionRepository.findById(request1.ruleVersionId())
                                                            .orElseThrow(() -> new RuleNotFoundException("No rule version found with ID:" + request1.ruleVersionId()));
            if (!seenRuleId.add(entity.getRule()
                                      .getId())) {
                throw new IllegalArgumentException("Duplicate rule encountered");
            }
            versionEntities.add(entity);
        }
        DecisionEntity decision1 = new DecisionEntity();
        decision1.setDecision(request.decision());
        decision1.setDecisionReasons(request.decisionReasons());
        decision1.setTransactionId(request.transactionId());
        decision1.setAmount(request.amount());
        decision1.setReceiverId(request.receiverId());
        decision1.setRiskScore(request.riskScore());
        decision1.setCurrency(request.currency());
        decision1.setSenderId(request.senderId());
        decision1.setSourceSystem(request.sourceSystem());
        decision1.setTransactionTimestamp(LocalDateTime.ofInstant(request.transactionTimestamp(), ZoneOffset.UTC));
        decision1.setDecisionTimestamp(LocalDateTime.now(ZoneOffset.UTC));
        decisionRepository.saveAndFlush(decision1);
        List<DecisionRuleResultEntity> ruleResultEntities = new ArrayList<>();
        for (int rules = 0; rules < ruleResultRequests.size(); rules++) {
            DecisionRuleResultEntity ruleResult = new DecisionRuleResultEntity();
            ruleResult.setDecision(decision1);
            ruleResult.setRuleVersion(versionEntities.get(rules));
            ruleResult.setTriggered(ruleResultRequests.get(rules)
                                                      .triggered());
            ruleResult.setContributionScore(ruleResultRequests.get(rules)
                                                              .contributionScore());
            ruleResult.setEvaluationDetails(ruleResultRequests.get(rules)
                                                              .evaluationDetails());
            ruleResultEntities.add(ruleResult);
        }
        decisionRuleResultRepository.saveAll(ruleResultEntities);
        return responseMapper.mapDecision(decision1);
    }

    @Transactional(readOnly = true)
    public DecisionResponse checkForExistence(DecisionRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Invalid create decision request");
        }
        DecisionResponse response = null;
        DecisionEntity decision = decisionRepository.findBySourceSystemAndTransactionId(request.sourceSystem(), request.transactionId())
                                                    .orElse(null);
        if (decision != null) {
            response = responseMapper.mapDecision(decision);
        }
        return response;
    }
}
