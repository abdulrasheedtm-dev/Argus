package com.argus.riskengine.audit;

import com.argus.riskengine.audit.model.AuditEvent;

public interface AuditLogger {
    void log(AuditEvent event);
}
