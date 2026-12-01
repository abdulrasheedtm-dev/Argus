package com.argus.riskengine.decisions.controller;

import com.argus.riskengine.decisions.dto.DecisionResponse;
import com.argus.riskengine.decisions.dto.DecisionRuleResultResponse;
import com.argus.riskengine.decisions.service.DecisionService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/decisions/v1")
public class DecisionController {
    private final DecisionService decisionService;

    public DecisionController(DecisionService decisionService) {
        this.decisionService = decisionService;
    }

    @GetMapping
    public ResponseEntity<Page<DecisionResponse>> getAllDecisions(@RequestParam(defaultValue = "0") int number, @RequestParam(defaultValue = "20") int size) {
        Page<DecisionResponse> responses = decisionService.getAllDecisions(number, size);
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/{decisionId}/rule-results")
    public ResponseEntity<Page<DecisionRuleResultResponse>> getAllDecisionRuleResults(@PathVariable("decisionId") Integer decisionId, @RequestParam(defaultValue = "0") int number, @RequestParam(defaultValue = "20") int size) {
        Page<DecisionRuleResultResponse> responses = decisionService.getAllDecisionRuleResults(number, size, decisionId);
        return ResponseEntity.ok(responses);
    }
}
