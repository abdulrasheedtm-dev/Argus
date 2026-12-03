package com.argus.riskengine.groundtruth.controller;

import com.argus.riskengine.groundtruth.dto.GroundTruthCreateRequest;
import com.argus.riskengine.groundtruth.dto.GroundTruthResponse;
import com.argus.riskengine.groundtruth.service.GroundTruthService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
@RequestMapping("/api/ground-truth/v1")
public class GroundTruthController {
    private final GroundTruthService groundTruthService;

    public GroundTruthController(GroundTruthService groundTruthService) {
        this.groundTruthService = groundTruthService;
    }

    @PostMapping
    public ResponseEntity<GroundTruthResponse> createGroundTruth(Authentication authentication, @Valid @RequestBody GroundTruthCreateRequest request) {
        Integer actorId = (Integer) authentication.getPrincipal();
        GroundTruthResponse response = groundTruthService.createGroundTruth(request, actorId);
        return ResponseEntity.status(HttpStatus.CREATED)
                             .body(response);
    }

    @GetMapping
    public ResponseEntity<Page<GroundTruthResponse>> getAllGroundTruths(@RequestParam(defaultValue = "0") int number, @RequestParam(defaultValue = "20") int size) {
        Page<GroundTruthResponse> groundTruthResponses = groundTruthService.getAllGroundTruths(number, size);
        return ResponseEntity.ok(groundTruthResponses);
    }

}
