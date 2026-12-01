package com.argus.riskengine.rules.controller;

import com.argus.riskengine.rules.dto.RuleConfigurationUpdateRequest;
import com.argus.riskengine.rules.dto.RuleResponse;
import com.argus.riskengine.rules.dto.RuleStatusUpdateRequest;
import com.argus.riskengine.rules.dto.RuleVersionResponse;
import com.argus.riskengine.rules.mapper.RuleResponseMapper;
import com.argus.riskengine.rules.mapper.RuleVersionResponseMapper;
import com.argus.riskengine.rules.model.RuleEntity;
import com.argus.riskengine.rules.model.RuleRequest;
import com.argus.riskengine.rules.model.RuleVersionEntity;
import com.argus.riskengine.rules.service.RuleManagementService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/rules/v1")
public class RuleController {
    private final RuleManagementService ruleManagementService;
    private final RuleResponseMapper ruleResponseMapper;
    private final RuleVersionResponseMapper ruleVersionResponseMapper;

    public RuleController(RuleManagementService ruleManagementService, RuleResponseMapper ruleResponseMapper, RuleVersionResponseMapper ruleVersionResponseMapper) {
        this.ruleManagementService = ruleManagementService;
        this.ruleResponseMapper = ruleResponseMapper;
        this.ruleVersionResponseMapper = ruleVersionResponseMapper;
    }

    @PostMapping
    public ResponseEntity<Integer> createRule(@RequestBody RuleRequest request, Authentication authentication, HttpServletRequest httpServletRequest) {
        Integer actorUserId = (Integer) authentication.getPrincipal();
        String ipAddress = httpServletRequest.getRemoteAddr();
        Integer ruleId = ruleManagementService.createRule(request, actorUserId, ipAddress);
        return ResponseEntity.status(HttpStatus.CREATED)
                             .body(ruleId);
    }

    @PutMapping("/{ruleCode}/configuration")
    public ResponseEntity<Integer> updateRuleConfiguration(@RequestBody RuleConfigurationUpdateRequest updateRequest, @PathVariable("ruleCode") String ruleCode, Authentication authentication, HttpServletRequest httpServletRequest) {
        Integer actorUserId = (Integer) authentication.getPrincipal();
        String ipAddress = httpServletRequest.getRemoteAddr();
        Integer ruleId = ruleManagementService.updateRuleConfiguration(ruleCode, updateRequest.configuration(), actorUserId, ipAddress);
        return ResponseEntity.ok(ruleId);
    }

    @PatchMapping("/{ruleCode}/status")
    public ResponseEntity<Void> changeStatus(@RequestBody RuleStatusUpdateRequest request, @PathVariable("ruleCode") String ruleCode, Authentication authentication, HttpServletRequest httpServletRequest) {
        Integer actorUserId = (Integer) authentication.getPrincipal();
        String ipAddress = httpServletRequest.getRemoteAddr();
        ruleManagementService.changeStatus(request.enabled(), ruleCode, actorUserId, ipAddress);
        return ResponseEntity.ok()
                             .build();
    }

    @GetMapping
    public ResponseEntity<Page<RuleResponse>> getAllRules(@RequestParam(defaultValue = "0") int number, @RequestParam(defaultValue = "20") int size) {
        Page<RuleEntity> ruleEntities = ruleManagementService.getAllRules(number, size);
        Page<RuleResponse> responses = ruleEntities.map(ruleResponseMapper::mapRule);
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/versions")
    public ResponseEntity<Page<RuleVersionResponse>> getAllRuleVersions(@RequestParam(defaultValue = "0") int number, @RequestParam(defaultValue = "20") int size) {
        Page<RuleVersionEntity> ruleVersionEntities = ruleManagementService.getAllRuleVersions(number, size);
        Page<RuleVersionResponse> responses = ruleVersionEntities.map(ruleVersionResponseMapper::mapRuleVersion);
        return ResponseEntity.ok(responses);
    }
}
