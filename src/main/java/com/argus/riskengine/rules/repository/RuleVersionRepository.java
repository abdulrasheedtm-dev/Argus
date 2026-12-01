package com.argus.riskengine.rules.repository;

import com.argus.riskengine.rules.model.RuleEntity;
import com.argus.riskengine.rules.model.RuleVersionEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RuleVersionRepository extends JpaRepository<RuleVersionEntity, Integer> {

    Optional<RuleVersionEntity> findByRuleAndVersion(RuleEntity rule, Integer version);

    Optional<RuleVersionEntity> findByRule_idAndVersion(Integer ruleId, Integer version);

    @Override
    @EntityGraph(attributePaths = {"rule", "createdBy"})
    Page<RuleVersionEntity> findAll(Pageable pageable);
}
