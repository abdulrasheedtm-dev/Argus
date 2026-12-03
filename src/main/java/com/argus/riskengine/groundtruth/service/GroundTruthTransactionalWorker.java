package com.argus.riskengine.groundtruth.service;

import com.argus.riskengine.common.exception.BadRequestException;
import com.argus.riskengine.common.exception.DecisionNotFoundException;
import com.argus.riskengine.common.exception.UserNotFoundException;
import com.argus.riskengine.decisions.model.DecisionEntity;
import com.argus.riskengine.decisions.repository.DecisionRepository;
import com.argus.riskengine.groundtruth.dto.GroundTruthCreateRequest;
import com.argus.riskengine.groundtruth.dto.GroundTruthResponse;
import com.argus.riskengine.groundtruth.mapper.GroundTruthResponseMapper;
import com.argus.riskengine.groundtruth.model.GroundTruthEntity;
import com.argus.riskengine.groundtruth.repository.GroundTruthRepository;
import com.argus.riskengine.users.model.UserEntity;
import com.argus.riskengine.users.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class GroundTruthTransactionalWorker {
    private final GroundTruthResponseMapper groundTruthResponseMapper;
    private final UserRepository userRepository;
    private final DecisionRepository decisionRepository;
    private final GroundTruthRepository groundTruthRepository;
    private final ExistingCheckHelper existingCheckHelper;

    public GroundTruthTransactionalWorker(GroundTruthResponseMapper groundTruthResponseMapper, UserRepository userRepository, DecisionRepository decisionRepository, GroundTruthRepository groundTruthRepository, ExistingCheckHelper existingCheckHelper) {
        this.decisionRepository = decisionRepository;
        this.groundTruthRepository = groundTruthRepository;
        this.groundTruthResponseMapper = groundTruthResponseMapper;
        this.userRepository = userRepository;
        this.existingCheckHelper = existingCheckHelper;
    }

    @Transactional
    public GroundTruthResponse createGroundTruth(GroundTruthCreateRequest request, Integer actorId) {
        if (request == null || request.decisionId() == null || request.decisionId() <= 0 || actorId == null || actorId <= 0) {
            throw new BadRequestException("Invalid create ground truth request");
        }
        DecisionEntity decision = decisionRepository.findById(request.decisionId())
                                                    .orElseThrow(() -> new DecisionNotFoundException("No decision found with this ID:" + request.decisionId()));
        UserEntity user = userRepository.findById(actorId)
                                        .orElseThrow(() -> new UserNotFoundException("No user found with this ID:" + actorId));
        GroundTruthEntity checkExistence = groundTruthRepository.findByDecision_id(request.decisionId())
                                                                .orElse(null);
        GroundTruthResponse existenceResponse = existingCheckHelper.checkExistence(checkExistence, request, actorId);
        if (existenceResponse != null) {
            return existenceResponse;
        }
        GroundTruthEntity groundTruth = new GroundTruthEntity();
        groundTruth.setDecision(decision);
        groundTruth.setVerifiedBy(user);
        groundTruth.setActualOutcome(request.actualOutcome());
        groundTruth.setVerificationSource(request.verificationSource());
        groundTruth.setVerifiedAt(LocalDateTime.now());
        groundTruth.setNotes(request.notes());
        return groundTruthResponseMapper.mapGroundTruth(groundTruthRepository.saveAndFlush(groundTruth));

    }

    @Transactional(readOnly = true)
    public GroundTruthResponse checkIfExists(GroundTruthCreateRequest request, Integer actorId) {
        if (request == null || request.decisionId() == null || request.decisionId() <= 0 || actorId == null || actorId <= 0) {
            throw new BadRequestException("Invalid create ground truth request");
        }
        GroundTruthEntity checkExistence = groundTruthRepository.findByDecision_id(request.decisionId())
                                                                .orElse(null);

        return existingCheckHelper.checkExistence(checkExistence, request, actorId);
    }
}
