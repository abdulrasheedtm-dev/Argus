package com.argus.riskengine.activity;

import com.argus.riskengine.simulator.model.TransactionEvent;

import java.time.Instant;

public interface AccountActivityTracker {
    void record(TransactionEvent event);

    AccountActivitySnapshot getActivity(Integer accountId, Instant from, Instant to);

    AccountRelationshipSnapshot getRelationshipActivity(Integer senderId, Integer recipientId, Instant from, Instant to);

    AccountSecurityActivitySnapshot getSecurityActivity(Integer accountId, Instant from, Instant to);
}
