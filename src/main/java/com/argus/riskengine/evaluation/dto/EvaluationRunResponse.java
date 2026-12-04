package com.argus.riskengine.evaluation.dto;

import com.argus.riskengine.common.enums.EvaluationStatus;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EvaluationRunResponse(Integer id, String runName, Integer startedByUserId, Integer totalEvaluated,
                                    Integer truePositives, Integer trueNegatives, Integer falsePositives,
                                    Integer falseNegatives, BigDecimal precisionScore, BigDecimal recall,
                                    BigDecimal falsePositiveRate, BigDecimal falseNegativeRate, LocalDateTime startedAt,
                                    LocalDateTime completedAt, EvaluationStatus status) {
    public EvaluationRunResponse {
        if (id == null || id <= 0 || !StringUtils.hasText(runName) || runName.length() > 100 || startedByUserId == null || startedByUserId <= 0 || startedAt == null || status == null || truePositives == null || truePositives < 0 || trueNegatives == null || trueNegatives < 0 || falsePositives == null || falsePositives < 0 || falseNegatives == null || falseNegatives < 0 || totalEvaluated == null || totalEvaluated < 0) {
            throw new IllegalStateException("Invalid evaluation run response");
        }
        if (status.equals(EvaluationStatus.RUNNING) && completedAt != null) {
            throw new IllegalStateException("Invalid evaluation run response");
        }
        if (status.equals(EvaluationStatus.COMPLETED) && completedAt == null) {
            throw new IllegalStateException("Invalid evaluation run response");
        }
        if (status.equals(EvaluationStatus.FAILED) && completedAt == null) {
            throw new IllegalStateException("Invalid evaluation run response");
        }
    }
}
