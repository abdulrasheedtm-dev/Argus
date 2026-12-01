package com.argus.riskengine.decisions.repository;

import com.argus.riskengine.decisions.model.DecisionRuleResultEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DecisionRuleResultRepository extends JpaRepository<DecisionRuleResultEntity, Integer> {
    @EntityGraph(attributePaths = {"ruleVersion", "ruleVersion.rule"})
    Page<DecisionRuleResultEntity> findAllByDecision_id(Integer id, Pageable pageable);
}
