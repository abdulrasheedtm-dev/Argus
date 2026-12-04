package com.argus.riskengine.evaluation.mapper;

import com.argus.riskengine.evaluation.dto.EvaluationRunResponse;
import com.argus.riskengine.evaluation.model.EvaluationEntity;
import com.argus.riskengine.users.model.UserEntity;
import org.springframework.stereotype.Component;

@Component
public class EvaluationRunResponseMapper {

    public EvaluationRunResponse mapEvaluationRun(EvaluationEntity evaluation) {
        if (evaluation == null) {
            throw new IllegalStateException("Invalid evaluation response map request");
        }
        UserEntity user = evaluation.getStartedBy();
        if (user == null) {
            throw new IllegalStateException("Invalid evaluation relationship");
        }
        Integer userId = user.getId();
        if (userId == null || userId <= 0) {
            throw new IllegalStateException("Invalid evaluation relationship");
        }
        return new EvaluationRunResponse(evaluation.getId(), evaluation.getRunName(), userId, evaluation.getTotalEvaluated(), evaluation.getTruePositives(), evaluation.getTrueNegatives(), evaluation.getFalsePositives(), evaluation.getFalseNegatives(), evaluation.getPrecisionScore(), evaluation.getRecall(), evaluation.getFalsePositiveRate(), evaluation.getFalseNegativeRate(), evaluation.getStartedAt(), evaluation.getCompletedAt(), evaluation.getStatus());
    }
}
