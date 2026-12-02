package com.argus.riskengine.alerts.mapper;

import com.argus.riskengine.alerts.dto.AlertResponse;
import com.argus.riskengine.alerts.model.AlertEntity;
import com.argus.riskengine.decisions.model.DecisionEntity;
import org.springframework.stereotype.Component;

@Component
public class AlertResponseMapper {

    public AlertResponse mapAlertResponse(AlertEntity alert) {
        if (alert == null) {
            throw new IllegalArgumentException("Invalid alert response map request");
        }
        DecisionEntity decision = alert.getDecision();
        if (decision == null) {
            throw new IllegalStateException("Invalid alert response map request");
        }
        return new AlertResponse(alert.getId(), decision.getId(), alert.getSeverity(), alert.getStatus(), alert.getCreatedAt(), alert.getUpdatedAt());
    }
}
