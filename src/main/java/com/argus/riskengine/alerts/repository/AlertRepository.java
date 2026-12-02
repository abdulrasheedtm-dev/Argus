package com.argus.riskengine.alerts.repository;

import com.argus.riskengine.alerts.model.AlertEntity;
import com.argus.riskengine.common.enums.AlertStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;

public interface AlertRepository extends JpaRepository<AlertEntity, Integer> {
    Optional<AlertEntity> findByDecision_id(Integer decisionId);

    Page<AlertEntity> findByStatus(AlertStatus status, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<AlertEntity> findForUpdateById(Integer id);
}
