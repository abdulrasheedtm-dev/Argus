package com.argus.riskengine.groundtruth.service;

import com.argus.riskengine.common.exception.BadRequestException;
import com.argus.riskengine.groundtruth.dto.GroundTruthCreateRequest;
import com.argus.riskengine.groundtruth.dto.GroundTruthResponse;
import com.argus.riskengine.groundtruth.mapper.GroundTruthResponseMapper;
import com.argus.riskengine.groundtruth.model.GroundTruthEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Objects;

@Component
public class ExistingCheckHelper {
    private final GroundTruthResponseMapper groundTruthResponseMapper;

    public ExistingCheckHelper(GroundTruthResponseMapper groundTruthResponseMapper) {
        this.groundTruthResponseMapper = groundTruthResponseMapper;
    }

    public GroundTruthResponse checkExistence(GroundTruthEntity checkExistence, GroundTruthCreateRequest request, Integer actorId) {
        GroundTruthResponse response = null;
        if (checkExistence != null) {
            if (checkExistence.getDecision() == null || checkExistence.getVerifiedBy() == null) {
                throw new IllegalStateException("Invalid ground truth relation");
            }
            if (checkExistence.getVerifiedBy()
                              .getId() == null || checkExistence.getDecision()
                                                                .getId() == null) {
                throw new IllegalStateException("Invalid ground truth relation");
            }
            if (checkExistence.getActualOutcome() == null || !StringUtils.hasText(checkExistence.getVerificationSource())) {
                throw new IllegalStateException("Invalid ground truth relation");
            }
            if (checkExistence.getActualOutcome()
                              .equals(request.actualOutcome()) && checkExistence.getDecision()
                                                                                .getId()
                                                                                .equals(request.decisionId()) && checkExistence.getVerifiedBy()
                                                                                                                               .getId()
                                                                                                                               .equals(actorId) && checkExistence.getVerificationSource()
                                                                                                                                                                 .equals(request.verificationSource()) && Objects.equals(checkExistence.getNotes(), request.notes())) {
                response = groundTruthResponseMapper.mapGroundTruth(checkExistence);
            } else {
                throw new BadRequestException("Conflicting ground truth already exists for this decision:" + request.decisionId());
            }
        }
        return response;
    }
}
