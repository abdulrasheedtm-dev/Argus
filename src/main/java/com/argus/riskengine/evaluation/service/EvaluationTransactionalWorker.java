package com.argus.riskengine.evaluation.service;

import com.argus.riskengine.common.enums.EvaluationStatus;
import com.argus.riskengine.common.exception.BadRequestException;
import com.argus.riskengine.common.exception.EvaluationNotFoundException;
import com.argus.riskengine.common.exception.UserNotFoundException;
import com.argus.riskengine.evaluation.dto.EvaluationRunCreateRequest;
import com.argus.riskengine.evaluation.dto.EvaluationRunResponse;
import com.argus.riskengine.evaluation.mapper.EvaluationRunResponseMapper;
import com.argus.riskengine.evaluation.model.EvaluationEntity;
import com.argus.riskengine.evaluation.repository.EvaluationRunRepository;
import com.argus.riskengine.users.model.UserEntity;
import com.argus.riskengine.users.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

@Service
public class EvaluationTransactionalWorker {
    private static final int MAX_SIZE = 100;
    private final UserRepository userRepository;
    private final EvaluationRunRepository evaluationRunRepository;
    private final EvaluationRunResponseMapper evaluationRunResponseMapper;

    public EvaluationTransactionalWorker(UserRepository userRepository, EvaluationRunRepository evaluationRunRepository, EvaluationRunResponseMapper evaluationRunResponseMapper) {
        this.evaluationRunRepository = evaluationRunRepository;
        this.evaluationRunResponseMapper = evaluationRunResponseMapper;
        this.userRepository = userRepository;
    }

    @Transactional
    public EvaluationRunResponse persistEvaluation(EvaluationRunCreateRequest runCreateRequest, Integer actorId) {
        if (runCreateRequest == null || actorId == null || actorId <= 0 || !StringUtils.hasText(runCreateRequest.runName()) || runCreateRequest.runName()
                                                                                                                                               .length() > 100) {
            throw new BadRequestException("Invalid evaluation create request");
        }
        UserEntity user = userRepository.findById(actorId)
                                        .orElseThrow(() -> new UserNotFoundException("No user found with this Id:" + actorId));
        EvaluationEntity evaluation = new EvaluationEntity();
        evaluation.setRunName(runCreateRequest.runName());
        evaluation.setStartedBy(user);
        evaluation.setTotalEvaluated(0);
        evaluation.setTruePositives(0);
        evaluation.setTrueNegatives(0);
        evaluation.setFalsePositives(0);
        evaluation.setFalseNegatives(0);
        evaluation.setRecall(null);
        evaluation.setFalseNegativeRate(null);
        evaluation.setPrecisionScore(null);
        evaluation.setFalsePositiveRate(null);
        evaluation.setStatus(EvaluationStatus.RUNNING);
        evaluation.setCompletedAt(null);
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
