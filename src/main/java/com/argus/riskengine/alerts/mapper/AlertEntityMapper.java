package com.argus.riskengine.alerts.mapper;

import com.argus.riskengine.alerts.dto.AlertRequest;
import com.argus.riskengine.alerts.model.AlertEntity;
import com.argus.riskengine.common.enums.AlertStatus;
import com.argus.riskengine.decisions.model.DecisionEntity;
import org.springframework.stereotype.Component;

@Component
public class AlertEntityMapper {

    public AlertEntity mapAlertEntity(AlertRequest request, DecisionEntity decision) {
        if (request == null || decision == null) {
            throw new IllegalArgumentException("Invalid alert entity map request ");
        }
        AlertEntity alert = new AlertEntity();
        alert.setDecision(decision);
        alert.setStatus(AlertStatus.OPEN);
        alert.setSeverity(request.severity());
        return alert;
    }
}
