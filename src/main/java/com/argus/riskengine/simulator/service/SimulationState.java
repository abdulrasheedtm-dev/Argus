package com.argus.riskengine.simulator.service;

import com.argus.riskengine.simulator.model.SimulationStatus;
import org.springframework.stereotype.Service;

import java.util.concurrent.atomic.AtomicReference;

@Service
public class SimulationState {
    private final AtomicReference<SimulationStatus> status = new AtomicReference<>(SimulationStatus.IDLE);

    public boolean tryStart() {
        return status.compareAndSet(SimulationStatus.IDLE, SimulationStatus.RUNNING);
    }

    public boolean markCompleted() {
        return status.compareAndSet(SimulationStatus.RUNNING, SimulationStatus.COMPLETED);
    }

    public boolean markCancelled() {
        return status.compareAndSet(SimulationStatus.RUNNING, SimulationStatus.CANCELLED);
    }

    public boolean reset() {
        SimulationStatus currentStatus = status.get();
        if (currentStatus != SimulationStatus.COMPLETED && currentStatus != SimulationStatus.CANCELLED && currentStatus != SimulationStatus.FAILED) {
            return false;
        }
        return status.compareAndSet(currentStatus, SimulationStatus.IDLE);
    }

    public boolean markFailed() {
        return status.compareAndSet(SimulationStatus.RUNNING, SimulationStatus.FAILED);
    }

    public boolean releaseAfterSubmissionFailure() {
        return status.compareAndSet(SimulationStatus.RUNNING, SimulationStatus.IDLE);
    }

    public SimulationStatus getStatus() {
        return status.get();
    }
}
