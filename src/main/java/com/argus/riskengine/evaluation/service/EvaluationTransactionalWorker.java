package com.argus.riskengine.evaluation.service;

import com.argus.riskengine.common.enums.ActualOutcome;
import com.argus.riskengine.common.enums.EvaluationStatus;
import com.argus.riskengine.common.exception.BadRequestException;
import com.argus.riskengine.common.exception.EvaluationNotFoundException;
import com.argus.riskengine.common.exception.UserNotFoundException;
import com.argus.riskengine.decisions.model.DecisionOutcome;
import com.argus.riskengine.evaluation.dto.EvaluationRunCreateRequest;
import com.argus.riskengine.evaluation.dto.EvaluationRunResponse;
import com.argus.riskengine.evaluation.mapper.EvaluationRunResponseMapper;
import com.argus.riskengine.evaluation.model.EvaluationEntity;
import com.argus.riskengine.evaluation.repository.EvaluationRunRepository;
import com.argus.riskengine.groundtruth.repository.GroundTruthRepository;
import com.argus.riskengine.users.model.UserEntity;
import com.argus.riskengine.users.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class EvaluationTransactionalWorker {
    private static final int MAX_SIZE = 100;
    private final UserRepository userRepository;
    private final EvaluationRunRepository evaluationRunRepository;
    private final EvaluationRunResponseMapper evaluationRunResponseMapper;
    private final GroundTruthRepository groundTruthRepository;

    public EvaluationTransactionalWorker(UserRepository userRepository, EvaluationRunRepository evaluationRunRepository, EvaluationRunResponseMapper evaluationRunResponseMapper, GroundTruthRepository groundTruthRepository) {
        this.evaluationRunRepository = evaluationRunRepository;
        this.evaluationRunResponseMapper = evaluationRunResponseMapper;
        this.userRepository = userRepository;
        this.groundTruthRepository = groundTruthRepository;
    }

    @Transactional
    public EvaluationRunResponse persistEvaluation(EvaluationRunCreateRequest runCreateRequest, Integer actorId) {
        if (runCreateRequest == null || actorId == null || actorId <= 0 || !StringUtils.hasText(runCreateRequest.runName()) || runCreateRequest.runName()
                                                                                                                                               .length() > 100) {
            throw new BadRequestException("Invalid evaluation create request");
        }
        long truePositives = 0;
        long trueNegatives = 0;
        long falsePositives = 0;
        long falseNegatives = 0;
        long totalEvaluated = 0;
        UserEntity user = userRepository.findById(actorId)
                                        .orElseThrow(() -> new UserNotFoundException("No user found with this Id:" + actorId));
        List<Object[]> count = groundTruthRepository.countByActualOutcomeAndDecision_decision();
        for (Object[] row : count) {
            boolean flagged = !row[1].equals(DecisionOutcome.ALLOW);
            if (row[0].equals(ActualOutcome.FRAUD) && flagged) {
                truePositives += (long) row[2];
            }
            if (row[0].equals(ActualOutcome.FRAUD) && !flagged) {
                falseNegatives += (long) row[2];
            }
            if (row[0].equals(ActualOutcome.LEGITIMATE) && flagged) {
                falsePositives += (long) row[2];
            }
            if (row[0].equals(ActualOutcome.LEGITIMATE) && !flagged) {
                trueNegatives += (long) row[2];
            }
        }
        totalEvaluated = truePositives + trueNegatives + falsePositives + falseNegatives;
        long tpFp = truePositives + falsePositives;
        long tpFn = truePositives + falseNegatives;
        long fpTn = falsePositives + trueNegatives;
        long fnTp = falseNegatives + truePositives;
        BigDecimal precision = tpFp <= 0 ? null : BigDecimal.valueOf(truePositives)
                                                            .divide(BigDecimal.valueOf(tpFp), 4, RoundingMode.HALF_UP);
        BigDecimal recall = tpFn <= 0 ? null : BigDecimal.valueOf(truePositives)
                                                         .divide(BigDecimal.valueOf(tpFn), 4, RoundingMode.HALF_UP);
        BigDecimal falsePositiveRate = fpTn <= 0 ? null : BigDecimal.valueOf(falsePositives)
                                                                    .divide(BigDecimal.valueOf(fpTn), 4, RoundingMode.HALF_UP);
        BigDecimal falseNegativeRate = fnTp <= 0 ? null : BigDecimal.valueOf(falseNegatives)
                                                                    .divide(BigDecimal.valueOf(fnTp), 4, RoundingMode.HALF_UP);
        EvaluationEntity evaluation = new EvaluationEntity();
        evaluation.setRunName(runCreateRequest.runName());
        evaluation.setStartedBy(user);
        evaluation.setTotalEvaluated(Math.toIntExact(totalEvaluated));
        evaluation.setTruePositives(Math.toIntExact(truePositives));
        evaluation.setTrueNegatives(Math.toIntExact(trueNegatives));
        evaluation.setFalsePositives(Math.toIntExact(falsePositives));
        evaluation.setFalseNegatives(Math.toIntExact(falseNegatives));
        evaluation.setRecall(recall);
        evaluation.setFalseNegativeRate(falseNegativeRate);
        evaluation.setPrecisionScore(precision);
        evaluation.setFalsePositiveRate(falsePositiveRate);
        evaluation.setStatus(EvaluationStatus.COMPLETED);
        evaluation.setCompletedAt(LocalDateTime.now());
        evaluation.setStartedAt(LocalDateTime.now());
        evaluationRunRepository.saveAndFlush(evaluation);
        return evaluationRunResponseMapper.mapEvaluationRun(evaluation);
    }

    @Transactional(readOnly = true)
    public EvaluationRunResponse getById(Integer evalId) {
        if (evalId == null || evalId <= 0) {
            throw new BadRequestException("Invalid get evaluation request");
        }
        EvaluationEntity evaluation = evaluationRunRepository.findById(evalId)
                                                             .orElseThrow(() -> new EvaluationNotFoundException("No evaluation found with this ID:" + evalId));
        return evaluationRunResponseMapper.mapEvaluationRun(evaluation);
    }

    @Transactional(readOnly = true)
    public Page<EvaluationRunResponse> getAll(int number, int size) {
        if (number < 0 || size <= 0 || size > MAX_SIZE) {
            throw new BadRequestException("Invalid pagination request");
        }
        PageRequest pageRequest = PageRequest.of(number, size, Sort.by(Sort.Order.desc("startedAt"), Sort.Order.desc("id")));
        Page<EvaluationEntity> evaluationEntities = evaluationRunRepository.findAll(pageRequest);
        return evaluationEntities.map(evaluationRunResponseMapper::mapEvaluationRun);
    }

    @Transactional(readOnly = true)
    public Page<EvaluationRunResponse> getAllByStatus(int number, int size, EvaluationStatus status) {
        if (number < 0 || size <= 0 || size > MAX_SIZE || status == null) {
            throw new BadRequestException("Invalid pagination request");
        }
        PageRequest pageRequest = PageRequest.of(number, size, Sort.by(Sort.Order.desc("startedAt"), Sort.Order.desc("id")));
        Page<EvaluationEntity> evaluationEntities = evaluationRunRepository.findByStatus(status, pageRequest);
        return evaluationEntities.map(evaluationRunResponseMapper::mapEvaluationRun);
    }

}
