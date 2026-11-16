package com.argus.riskengine.simulator.service;

import com.argus.riskengine.simulator.model.AccountProfile;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;


@Service
public class AccountProfileRegistry {
    private final ConcurrentHashMap<Integer, AccountProfile> registry = new ConcurrentHashMap<>();
    private final AtomicInteger deviceId = new AtomicInteger(5000);
    private final AtomicInteger ipAddressSequence = new AtomicInteger(0);

    public AccountProfile getOrCreateProfile(Integer accountId) {
        if (accountId == null || accountId <= 0) {
            throw new IllegalArgumentException("Invalid account ID");
        }
        return registry.computeIfAbsent(accountId, id -> {
            if (ipAddressSequence.get() >= 65280) {
                throw new IllegalArgumentException("IP address allocation exhausted");
            }
            int currentCount = ipAddressSequence.incrementAndGet();
            int third = (currentCount - 1) / 256;
            int fourth = ((currentCount - 1) % 256) + 1;
            return new AccountProfile(id, deviceId.incrementAndGet(), "10.0." + third + "." + fourth);
        });

    }
}
