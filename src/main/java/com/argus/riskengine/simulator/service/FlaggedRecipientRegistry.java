package com.argus.riskengine.simulator.service;

import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

@Service
public class FlaggedRecipientRegistry {
    private final Set<Integer> flaggedRecipientIds = new HashSet<>();

    public void initializeRegistry() {
        for (int id = 1091; id <= 1100; id++) {
            flaggedRecipientIds.add(id);
        }
    }

    public Set<Integer> getAllFlaggedRecipientIds() {
        return Collections.unmodifiableSet(flaggedRecipientIds);
    }
}
