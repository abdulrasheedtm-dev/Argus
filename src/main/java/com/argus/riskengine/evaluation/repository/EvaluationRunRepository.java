package com.argus.riskengine.evaluation.repository;

import com.argus.riskengine.common.enums.EvaluationStatus;
import com.argus.riskengine.evaluation.model.EvaluationEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EvaluationRunRepository extends JpaRepository<EvaluationEntity, Integer> {
    Page<EvaluationEntity> findByStatus(EvaluationStatus status, Pageable pageable);
}
