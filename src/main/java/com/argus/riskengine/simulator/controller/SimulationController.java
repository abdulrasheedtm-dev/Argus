package com.argus.riskengine.simulator.controller;

import com.argus.riskengine.simulator.model.FraudScenarioConfiguration;
import com.argus.riskengine.simulator.model.SimulationStatus;
import com.argus.riskengine.simulator.service.SimulationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/simulator/v1")
public class SimulationController {
    private final SimulationService simulationService;

    public SimulationController(SimulationService simulationService) {
        this.simulationService = simulationService;
    }

    @PostMapping("/scenarios")
    public ResponseEntity<Void> startSimulation(@Valid @RequestBody FraudScenarioConfiguration fraudScenarioConfiguration) {
        simulationService.startSimulation(fraudScenarioConfiguration);
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                             .build();
    }

    @PostMapping("/cancel")
    public ResponseEntity<Void> cancelSimulation() {
        simulationService.cancelSimulation();
        return ResponseEntity.ok()
                             .build();
    }

    @GetMapping("/status")
    public ResponseEntity<SimulationStatus> getStatus() {
        SimulationStatus status = simulationService.getStatus();
        return ResponseEntity.ok(status);
    }
}
