package com.argus.riskengine.risk;

import com.argus.riskengine.risk.model.RiskSignalType;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class RiskExecutorRegistry {
    private final Map<RiskSignalType, RiskExecutor> riskExecutorMap;

    public RiskExecutorRegistry(List<RiskExecutor> executors) {
        if (executors == null || executors.isEmpty()) {
            throw new IllegalArgumentException("Invalid list of executors");
        }
        for (RiskExecutor executor : executors) {
            if (executor.supportedType() == null) {
                throw new IllegalArgumentException("Invalid supported type");
            }
        }
        this.riskExecutorMap = executors.stream()
                                        .collect(Collectors.toUnmodifiableMap(RiskExecutor::supportedType, Function.identity()));
    }

    public RiskExecutor getExecutor(RiskSignalType signalType) {
        if (signalType == null) {
            throw new IllegalArgumentException("Risk signal type cannot be null");
        }
        RiskExecutor executor = riskExecutorMap.get(signalType);
        if (executor == null) {
            throw new IllegalStateException("No executor registered for given key");
        }
        return executor;
    }
}
