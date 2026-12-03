package com.argus.riskengine.groundtruth.repository;

import com.argus.riskengine.groundtruth.model.GroundTruthEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface GroundTruthRepository extends JpaRepository<GroundTruthEntity, Integer> {
    Optional<GroundTruthEntity> findByDecision_id(Integer decisionId);

    boolean existsByDecision_id(Integer decisionId);

}
