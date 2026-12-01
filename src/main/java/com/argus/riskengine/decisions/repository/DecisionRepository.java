package com.argus.riskengine.decisions.repository;

import com.argus.riskengine.decisions.model.DecisionEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DecisionRepository extends JpaRepository<DecisionEntity, Integer> {

    Optional<DecisionEntity> findBySourceSystemAndTransactionId(String sourceSystem, String transactionId);

    Page<DecisionEntity> findBySourceSystem(String sourceSystem, Pageable pageable);
}
