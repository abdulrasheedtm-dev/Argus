package com.argus.riskengine.groundtruth.repository;

import com.argus.riskengine.groundtruth.model.GroundTruthEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GroundTruthRepository extends JpaRepository<GroundTruthEntity, Integer> {
}
