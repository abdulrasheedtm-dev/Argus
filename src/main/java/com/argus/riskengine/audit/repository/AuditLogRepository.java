package com.argus.riskengine.audit.repository;

import com.argus.riskengine.audit.model.AuditEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditEntity, Integer> {

}
