package com.argus.riskengine.simulator.service;

import com.argus.riskengine.common.exception.BadRequestException;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class SimulatorAccountRegistry {
    private final Set<Integer> accountIds = new HashSet<>();

    public void initializeRegistry() {
        for (int id = 1001; id <= 1090; id++) {
            accountIds.add(id);
        }
    }

    public Set<Integer> getAllAccountIds() {
        return Collections.unmodifiableSet(accountIds);
    }

    public List<Integer> getEligibleRecipients(Integer sourceAccountId) {
        if (sourceAccountId == null || !accountIds.contains(sourceAccountId)) {
            throw new BadRequestException("Invalid ID configuration");
        }
        return accountIds.stream()
                         .filter(id -> !Objects.equals(id, sourceAccountId))
                         .toList();
    }
}
