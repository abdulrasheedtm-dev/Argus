package com.argus.riskengine.alerts.controller;

import com.argus.riskengine.alerts.dto.AlertResponse;
import com.argus.riskengine.alerts.dto.AlertStatusUpdateRequest;
import com.argus.riskengine.alerts.service.AlertService;
import com.argus.riskengine.common.enums.AlertStatus;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/alerts/v1")
public class AlertController {
    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<AlertResponse> getAlertById(@PathVariable("id") Integer alertId) {
        AlertResponse response = alertService.getAlertById(alertId);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<Page<AlertResponse>> getAllAlerts(@RequestParam(defaultValue = "0") int number, @RequestParam(defaultValue = "20") int size) {
        Page<AlertResponse> response = alertService.getAllAlerts(number, size);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<Page<AlertResponse>> getAlertsByStatus(@PathVariable("status") AlertStatus status, @RequestParam(defaultValue = "0") int number, @RequestParam(defaultValue = "20") int size) {
        Page<AlertResponse> response = alertService.getAlertByStatus(number, size, status);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<AlertResponse> updateStatus(@PathVariable("id") Integer alertId, @Valid @RequestBody AlertStatusUpdateRequest request) {
        AlertResponse response = alertService.updateAlertStatus(request.status(), alertId);
        return ResponseEntity.ok(response);
    }
}

