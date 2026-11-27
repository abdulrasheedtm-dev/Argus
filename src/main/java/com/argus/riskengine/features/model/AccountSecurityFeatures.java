package com.argus.riskengine.features.model;

import java.util.List;

public record AccountSecurityFeatures(List<Integer> observedDeviceIds, List<String> observedIpAddresses) {
    public AccountSecurityFeatures {
        if (observedDeviceIds == null || observedIpAddresses == null) {
            throw new IllegalArgumentException("Security features cannot be null");
        }
        observedDeviceIds = List.copyOf(observedDeviceIds);
        observedIpAddresses = List.copyOf(observedIpAddresses);
    }
}
