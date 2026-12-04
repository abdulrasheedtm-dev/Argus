package com.argus.riskengine.evaluation.service;

import com.argus.riskengine.common.enums.EvaluationStatus;
import com.argus.riskengine.evaluation.dto.EvaluationRunCreateRequest;
import com.argus.riskengine.evaluation.dto.EvaluationRunResponse;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

@Service
public class EvaluationRunService {
    private final EvaluationTransactionalWorker evaluationTransactionalWorker;

    public EvaluationRunService(EvaluationTransactionalWorker evaluationTransactionalWorker) {
        this.evaluationTransactionalWorker = evaluationTransactionalWorker;
    }

    public EvaluationRunResponse createEvaluation(EvaluationRunCreateRequest runCreateRequest, Integer actorId) {
        return evaluationTransactionalWorker.persistEvaluation(runCreateRequest, actorId);
    }

    public EvaluationRunResponse getById(Integer evalId) {
        return evaluationTransactionalWorker.getById(evalId);
    }

    public Page<EvaluationRunResponse> getAllEvaluation(int number, int size) {
        return evaluationTransactionalWorker.getAll(number, size);
    }

    public Page<EvaluationRunResponse> getAllByStatus(int number, int size, EvaluationStatus status) {
        return evaluationTransactionalWorker.getAllByStatus(number, size, status);
    }

}
