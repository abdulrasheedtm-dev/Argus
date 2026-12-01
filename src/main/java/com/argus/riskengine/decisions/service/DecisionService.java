package com.argus.riskengine.decisions.service;

import com.argus.riskengine.common.exception.BadRequestException;
import com.argus.riskengine.common.exception.DecisionNotFoundException;
import com.argus.riskengine.decisions.dto.DecisionResponse;
import com.argus.riskengine.decisions.dto.DecisionRuleResultResponse;
import com.argus.riskengine.decisions.mapper.DecisionResponseMapper;
import com.argus.riskengine.decisions.mapper.DecisionRuleResultResponseMapper;
import com.argus.riskengine.decisions.model.DecisionEntity;
import com.argus.riskengine.decisions.model.DecisionRequest;
import com.argus.riskengine.decisions.model.DecisionRuleResultEntity;
import com.argus.riskengine.decisions.model.DecisionRuleResultRequest;
import com.argus.riskengine.decisions.repository.DecisionRepository;
import com.argus.riskengine.decisions.repository.DecisionRuleResultRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DecisionService {
    private static final int MAX_SIZE = 100;
    private final DecisionTransactionalWorker transactionalWorker;
    private final DecisionRepository decisionRepository;
    private final DecisionRuleResultRepository decisionRuleResultRepository;
    private final DecisionResponseMapper responseMapper;
    private final DecisionRuleResultResponseMapper ruleResultResponseMapper;

    public DecisionService(DecisionTransactionalWorker transactionalWorker, DecisionRepository decisionRepository, DecisionRuleResultRepository decisionRuleResultRepository, DecisionResponseMapper responseMapper, DecisionRuleResultResponseMapper ruleResultResponseMapper) {
        this.transactionalWorker = transactionalWorker;
        this.decisionRepository = decisionRepository;
        this.decisionRuleResultRepository = decisionRuleResultRepository;
        this.responseMapper = responseMapper;
        this.ruleResultResponseMapper = ruleResultResponseMapper;
    }

    public DecisionResponse persistDecision(DecisionRequest request, List<DecisionRuleResultRequest> ruleResultRequests) {
        DecisionResponse response;
        try {
            return transactionalWorker.createDecision(request, ruleResultRequests);
        } catch (DataIntegrityViolationException ex) {
            response = transactionalWorker.checkForExistence(request);
            if (response != null) {
                return response;
            }
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public Page<DecisionResponse> getAllDecisions(int number, int size) {
        if (number < 0 || size <= 0 || size > MAX_SIZE) {
            throw new BadRequestException("Invalid pagination data");
        }
        PageRequest request = PageRequest.of(number, size, Sort.by(Sort.Order.desc("decisionTimestamp"), Sort.Order.desc("id")));
        Page<DecisionEntity> decisionEntities = decisionRepository.findAll(request);
        return decisionEntities.map(responseMapper::mapDecision);
    }

    @Transactional(readOnly = true)
    public Page<DecisionRuleResultResponse> getAllDecisionRuleResults(int number, int size, Integer decisionId) {
        if (number < 0 || size <= 0 || size > MAX_SIZE || decisionId == null || decisionId <= 0) {
            throw new BadRequestException("Invalid pagination data");
        }
        decisionRepository.findById(decisionId)
                          .orElseThrow(() -> new DecisionNotFoundException("No decision found with this Id:" + decisionId));
        PageRequest request = PageRequest.of(number, size, Sort.by(Sort.Order.asc("ruleVersion.id")));
        Page<DecisionRuleResultEntity> ruleResultEntities = decisionRuleResultRepository.findAllByDecision_id(decisionId, request);
        return ruleResultEntities.map(ruleResultResponseMapper::mapRuleResults);
    }


}
