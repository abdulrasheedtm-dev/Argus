package com.argus.riskengine.alerts.service;

import com.argus.riskengine.alerts.dto.AlertRequest;
import com.argus.riskengine.alerts.dto.AlertResponse;
import com.argus.riskengine.alerts.mapper.AlertResponseMapper;
import com.argus.riskengine.alerts.model.AlertEntity;
import com.argus.riskengine.alerts.repository.AlertRepository;
import com.argus.riskengine.common.enums.AlertStatus;
import com.argus.riskengine.common.exception.AlertNotFoundException;
import com.argus.riskengine.common.exception.BadRequestException;
import com.argus.riskengine.decisions.model.DecisionEntity;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AlertService {
    private static final int MAX_SIZE = 100;
    private final AlertRepository alertRepository;
    private final AlertResponseMapper alertResponseMapper;
    private final AlertTransactionalWorker alertTransactionalWorker;

    public AlertService(AlertRepository alertRepository, AlertResponseMapper alertResponseMapper, AlertTransactionalWorker alertTransactionalWorker) {
        this.alertRepository = alertRepository;
        this.alertResponseMapper = alertResponseMapper;
        this.alertTransactionalWorker = alertTransactionalWorker;
    }

    public AlertResponse createAlert(AlertRequest request, DecisionEntity decision) {
        AlertResponse alert = null;
        try {
            if (request == null || decision == null) {
                throw new IllegalArgumentException("Invalid alert create request");
            }
            return alertTransactionalWorker.createAlert(request, decision);
        } catch (DataIntegrityViolationException ex) {

            alert = alertTransactionalWorker.checkForExistence(request);
            if (alert != null) {
                return alert;
            }
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public AlertResponse getAlertById(Integer id) {
        if (id == null || id <= 0) {
            throw new BadRequestException("Invalid get alert request");
        }
        AlertEntity alert = alertRepository.findById(id)
                                           .orElseThrow(() -> new AlertNotFoundException("Alert not found for this ID" + id));
        return alertResponseMapper.mapAlertResponse(alert);
    }

    @Transactional(readOnly = true)
    public Page<AlertResponse> getAllAlerts(int number, int size) {
        if (number < 0 || size <= 0 || size > MAX_SIZE) {
            throw new BadRequestException("Invalid pagination data");
        }
        PageRequest pageRequest = PageRequest.of(number, size, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        Page<AlertEntity> alertEntities = alertRepository.findAll(pageRequest);
        return alertEntities.map(alertResponseMapper::mapAlertResponse);
    }

    @Transactional(readOnly = true)
    public Page<AlertResponse> getAlertByStatus(int number, int size, AlertStatus status) {
        if (number < 0 || size <= 0 || size > MAX_SIZE || status == null) {
            throw new BadRequestException("Invalid get by status request");
        }
        PageRequest pageRequest = PageRequest.of(number, size, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        Page<AlertEntity> alertEntities = alertRepository.findByStatus(status, pageRequest);
        return alertEntities.map(alertResponseMapper::mapAlertResponse);
    }

    @Transactional
    public AlertResponse updateAlertStatus(AlertStatus status, Integer id) {
        if (status == null || id == null || id <= 0) {
            throw new BadRequestException("Invalid update status request");
        }
        AlertEntity alert = alertRepository.findForUpdateById(id)
                                           .orElseThrow(() -> new AlertNotFoundException("No alert found with this iD" + id));
        if (alert.getStatus()
                 .equals(status)) {
            return alertResponseMapper.mapAlertResponse(alert);
        }
        if (alert.getStatus()
                 .equals(AlertStatus.RESOLVED) && status.equals(AlertStatus.OPEN)) {
            throw new BadRequestException("Invalid status change request");
        }
        if (alert.getStatus()
                 .equals(AlertStatus.RESOLVED) && status.equals(AlertStatus.INVESTIGATING)) {
            throw new BadRequestException("Invalid status change request");
        }
        if (alert.getStatus()
                 .equals(AlertStatus.INVESTIGATING) && status.equals(AlertStatus.OPEN)) {
            throw new BadRequestException("Invalid status change request");
        }
        alert.setStatus(status);
        return alertResponseMapper.mapAlertResponse(alertRepository.saveAndFlush(alert));
    }
}
