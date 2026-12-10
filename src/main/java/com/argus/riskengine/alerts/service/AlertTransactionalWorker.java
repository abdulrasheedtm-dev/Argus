package com.argus.riskengine.alerts.service;

import com.argus.riskengine.alerts.dto.AlertRequest;
import com.argus.riskengine.alerts.dto.AlertResponse;
import com.argus.riskengine.alerts.mapper.AlertEntityMapper;
import com.argus.riskengine.alerts.mapper.AlertResponseMapper;
import com.argus.riskengine.alerts.model.AlertEntity;
import com.argus.riskengine.alerts.repository.AlertRepository;
import com.argus.riskengine.common.exception.BadRequestException;
import com.argus.riskengine.common.exception.DecisionNotFoundException;
import com.argus.riskengine.decisions.model.DecisionEntity;
import com.argus.riskengine.decisions.repository.DecisionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AlertTransactionalWorker {
    private final AlertRepository alertRepository;
    private final AlertEntityMapper alertEntityMapper;
    private final AlertResponseMapper alertResponseMapper;
    private final DecisionRepository decisionRepository;

    public AlertTransactionalWorker(AlertRepository alertRepository, AlertEntityMapper alertEntityMapper, AlertResponseMapper alertResponseMapper, DecisionRepository decisionRepository) {
        this.alertRepository = alertRepository;
        this.alertEntityMapper = alertEntityMapper;
        this.alertResponseMapper = alertResponseMapper;
        this.decisionRepository = decisionRepository;
    }

    @Transactional
    public AlertResponse createAlert(AlertRequest request) {
        if (request == null || request.decisionId() == null || request.decisionId() <= 0) {
            throw new IllegalArgumentException("Invalid alert create request");
        }
        DecisionEntity decision = decisionRepository.findById(request.decisionId())
                                                    .orElseThrow(() -> new DecisionNotFoundException("No decision found with this ID:" + request.decisionId()));
        AlertEntity existingAlert = alertRepository.findByDecision_id(request.decisionId())
                                                   .orElse(null);
        if (existingAlert != null) {
            return alertResponseMapper.mapAlertResponse(existingAlert);
        }
        return alertResponseMapper.mapAlertResponse(alertRepository.saveAndFlush(alertEntityMapper.mapAlertEntity(request, decision)));
    }

    @Transactional(readOnly = true)
    public AlertResponse checkForExistence(AlertRequest request) {
        if (request == null || request.decisionId() == null || request.decisionId() <= 0) {
            throw new BadRequestException("Invalid check request");
        }
        AlertEntity existingAlert = alertRepository.findByDecision_id(request.decisionId())
                                                   .orElse(null);
        return existingAlert == null ? null : alertResponseMapper.mapAlertResponse(existingAlert);
    }
}
