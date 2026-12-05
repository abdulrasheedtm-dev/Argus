package com.argus.riskengine.cases.repository;

import com.argus.riskengine.cases.model.CaseEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CaseEventRepository extends JpaRepository<CaseEventEntity, Integer> {
    List<CaseEventEntity> findAllByCaseEntity_idOrderByCreatedAtAscIdAsc(Integer caseId);

}
