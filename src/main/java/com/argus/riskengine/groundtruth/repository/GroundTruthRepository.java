package com.argus.riskengine.groundtruth.repository;

import com.argus.riskengine.groundtruth.model.GroundTruthEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface GroundTruthRepository extends JpaRepository<GroundTruthEntity, Integer> {
    @Query("SELECT gt.actualOutcome,d.decision ,COUNT(gt) FROM GroundTruthEntity gt JOIN gt.decision d GROUP BY gt.actualOutcome,d.decision")
    List<Object[]> countByActualOutcomeAndDecision_decision();

    Optional<GroundTruthEntity> findByDecision_id(Integer decisionId);

    boolean existsByDecision_id(Integer decisionId);

}
