package com.argus.riskengine.cases.controller;

import com.argus.riskengine.cases.dto.*;
import com.argus.riskengine.cases.service.CaseService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cases/v1")
public class CaseController {
    private final CaseService caseService;

    public CaseController(CaseService caseService) {
        this.caseService = caseService;
    }

    @PostMapping
    public ResponseEntity<CaseResponse> createCase(Authentication authentication, @Valid @RequestBody CaseCreateRequest request) {
        Integer actorId = (Integer) authentication.getPrincipal();
        CaseResponse response = caseService.createCase(request, actorId);
        return ResponseEntity.status(HttpStatus.CREATED)
                             .body(response);
    }

    @GetMapping
    public ResponseEntity<Page<CaseResponse>> getAllCases(@RequestParam(defaultValue = "0") int number, @RequestParam(defaultValue = "20") int size) {
        Page<CaseResponse> responses = caseService.getAllCase(number, size);
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/{caseId}")
    public ResponseEntity<CaseResponse> caseSummary(@PathVariable("caseId") Integer caseId) {
        CaseResponse response = caseService.getCaseById(caseId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{caseId}/details")
    public ResponseEntity<CaseDetailResponse> getCaseDetail(@PathVariable("caseId") Integer caseId) {
        CaseDetailResponse response = caseService.getCaseDetail(caseId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{caseId}/assignment")
    public ResponseEntity<CaseResponse> assignAnalyst(Authentication authentication, @Valid @RequestBody CaseAssignmentRequest request, @PathVariable("caseId") Integer caseId) {
        Integer actorId = (Integer) authentication.getPrincipal();
        CaseResponse response = caseService.assignCase(request, actorId, caseId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{caseId}/status")
    public ResponseEntity<CaseResponse> changeStatus(Authentication authentication, @Valid @RequestBody CaseStatusUpdateRequest request, @PathVariable("caseId") Integer caseId) {
        Integer actorId = (Integer) authentication.getPrincipal();
        CaseResponse response = caseService.updateCaseStatus(request, actorId, caseId);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{caseId}/alerts")
    public ResponseEntity<CaseDetailResponse> linkAlert(Authentication authentication, @Valid @RequestBody CaseAlertLinkRequest request, @PathVariable("caseId") Integer caseId) {
        Integer actorId = (Integer) authentication.getPrincipal();
        CaseDetailResponse response = caseService.linkAlert(request, actorId, caseId);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{caseId}/alerts/{alertId}")
    public ResponseEntity<CaseDetailResponse> unlinkAlert(Authentication authentication, @PathVariable("alertId") Integer alertId, @PathVariable("caseId") Integer caseId) {
        Integer actorId = (Integer) authentication.getPrincipal();
        CaseDetailResponse response = caseService.unLinkAlert(alertId, actorId, caseId);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{caseId}/notes")
    public ResponseEntity<CaseEventResponse> addInvestigationNote(Authentication authentication, @Valid @RequestBody CaseInvestigationNoteRequest request, @PathVariable("caseId") Integer caseId) {
        Integer actorId = (Integer) authentication.getPrincipal();
        CaseEventResponse response = caseService.addInvestigationNotes(request, caseId, actorId);
        return ResponseEntity.ok(response);
    }
}
