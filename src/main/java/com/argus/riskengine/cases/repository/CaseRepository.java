package com.argus.riskengine.cases.repository;

import com.argus.riskengine.cases.model.CaseEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;

public interface CaseRepository extends JpaRepository<CaseEntity, Integer> {

    Optional<CaseEntity> findByCaseReference(String caseReference);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CaseEntity> findForUpdateById(Integer id);
}
