package com.argus.riskengine.rules.repository;

import com.argus.riskengine.rules.model.RuleEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface RuleRepository extends JpaRepository<RuleEntity, Integer> {
    @EntityGraph(attributePaths = "activeVersion")
    List<RuleEntity> findByEnabledTrue();

    Optional<RuleEntity> findByRuleCode(String ruleCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<RuleEntity> findForUpdateByRuleCode(String ruleCode);

    @Override
    @EntityGraph(attributePaths = "activeVersion")
    Page<RuleEntity> findAll(Pageable pageable);
}
