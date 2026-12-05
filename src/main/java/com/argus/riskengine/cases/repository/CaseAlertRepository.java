package com.argus.riskengine.cases.repository;

import com.argus.riskengine.cases.model.CaseAlertEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface CaseAlertRepository extends JpaRepository<CaseAlertEntity, Integer> {
    List<CaseAlertEntity> findByCaseEntity_id(Integer id);

    Optional<CaseAlertEntity> findByAlert_id(Integer id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CaseAlertEntity> findForUpdateByAlert_id(Integer id);


}
