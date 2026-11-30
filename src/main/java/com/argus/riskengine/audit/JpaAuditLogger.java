package com.argus.riskengine.audit;

import com.argus.riskengine.audit.model.AuditEntity;
import com.argus.riskengine.audit.model.AuditEvent;
import com.argus.riskengine.audit.repository.AuditLogRepository;
import com.argus.riskengine.common.exception.UserNotFoundException;
import com.argus.riskengine.users.model.UserEntity;
import com.argus.riskengine.users.repository.UserRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
public class JpaAuditLogger implements AuditLogger {
    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    public JpaAuditLogger(AuditLogRepository auditLogRepository, UserRepository userRepository) {
        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void log(AuditEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("Invalid audit event");
        }
        UserEntity userEntity = null;
        if (event.actorUserId() != null) {
            userEntity = userRepository.findById(event.actorUserId())
                                       .orElseThrow(() -> new UserNotFoundException("No user found with this ID:" + event.actorUserId()));
        }
        AuditEntity audit = new AuditEntity();
        audit.setActor(userEntity);
        audit.setAction(event.action());
        audit.setDetails(event.details());
        audit.setEntityId(event.entityId());
        audit.setEntityType(event.entityType());
        audit.setIpAddress(event.ipAddress());
        auditLogRepository.save(audit);
    }
}
