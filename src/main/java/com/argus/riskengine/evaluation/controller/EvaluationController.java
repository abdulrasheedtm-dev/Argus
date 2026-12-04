package com.argus.riskengine.evaluation.controller;

import com.argus.riskengine.common.enums.EvaluationStatus;
import com.argus.riskengine.evaluation.dto.EvaluationRunCreateRequest;
import com.argus.riskengine.evaluation.dto.EvaluationRunResponse;
import com.argus.riskengine.evaluation.service.EvaluationRunService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/evaluation-runs/v1")
public class EvaluationController {
    private final EvaluationRunService evaluationRunService;

    public EvaluationController(EvaluationRunService evaluationRunService) {
        this.evaluationRunService = evaluationRunService;
    }

    @PostMapping
    public ResponseEntity<EvaluationRunResponse> createEvaluation(Authentication authentication, @Valid @RequestBody EvaluationRunCreateRequest runCreateRequest) {
        Integer actorId = (Integer) authentication.getPrincipal();
        EvaluationRunResponse response = evaluationRunService.createEvaluation(runCreateRequest, actorId);
        return ResponseEntity.status(HttpStatus.CREATED)
                             .body(response);
    }

    @GetMapping("/{evalId}")
    public ResponseEntity<EvaluationRunResponse> getById(@PathVariable("evalId") Integer evalId) {
        EvaluationRunResponse response = evaluationRunService.getById(evalId);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<Page<EvaluationRunResponse>> getAll(@RequestParam(defaultValue = "0") int number, @RequestParam(defaultValue = "20") int size) {
        Page<EvaluationRunResponse> responses = evaluationRunService.getAllEvaluation(number, size);
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<Page<EvaluationRunResponse>> getAllByStatus(@RequestParam(defaultValue = "0") int number, @RequestParam(defaultValue = "20") int size, @PathVariable("status") EvaluationStatus status) {
        Page<EvaluationRunResponse> responses = evaluationRunService.getAllByStatus(number, size, status);
        return ResponseEntity.ok(responses);
    }
}
