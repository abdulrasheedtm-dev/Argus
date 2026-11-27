package com.argus.riskengine.features.model;

import java.math.BigDecimal;

public record RelationshipFeatures(long transactionCount, BigDecimal totalAmount) {

    public RelationshipFeatures {
        if (totalAmount == null) {
            throw new IllegalArgumentException("Relationship features cannot be null");
        }
        if (transactionCount < 0) {
            throw new IllegalArgumentException("Transaction count must be greater than or equal to zero");
        }
        if (totalAmount.signum() < 0) {
            throw new IllegalArgumentException("Total amount must be greater than or equal to zero");
        }
    }
}
