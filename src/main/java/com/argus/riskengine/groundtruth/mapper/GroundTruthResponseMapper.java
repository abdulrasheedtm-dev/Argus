package com.argus.riskengine.groundtruth.mapper;

import com.argus.riskengine.decisions.model.DecisionEntity;
import com.argus.riskengine.groundtruth.dto.GroundTruthResponse;
import com.argus.riskengine.groundtruth.model.GroundTruthEntity;
import com.argus.riskengine.users.model.UserEntity;
import org.springframework.stereotype.Component;

@Component
public class GroundTruthResponseMapper {
    public GroundTruthResponse mapGroundTruth(GroundTruthEntity groundTruth) {
        if (groundTruth == null) {
            throw new IllegalStateException("Invalid ground truth map request");
        }
        DecisionEntity decision = groundTruth.getDecision();
        if (decision == null) {
            throw new IllegalStateException("Invalid ground truth map request");
        }
        UserEntity user = groundTruth.getVerifiedBy();
        if (user == null) {
            throw new IllegalStateException("Invalid ground truth map request");
        }
        Integer decisionId = decision.getId();
        Integer userId = user.getId();
        if (decisionId == null || decisionId <= 0 || userId == null || userId <= 0) {
            throw new IllegalStateException("Invalid ground truth map request");
        }
        return new GroundTruthResponse(groundTruth.getId(), decisionId, groundTruth.getActualOutcome(), userId, groundTruth.getVerificationSource(), groundTruth.getNotes(), groundTruth.getVerifiedAt(), groundTruth.getCreatedAt());
    }
}
