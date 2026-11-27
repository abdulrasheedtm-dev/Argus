package com.argus.riskengine.features.model;

import java.math.BigDecimal;

public record AccountActivityFeatures(long outgoingTransactionCount, BigDecimal outgoingTotalAmount,
                                      long incomingTransactionCount, BigDecimal incomingTotalAmount,
                                      long distinctOutgoingCounterparties, long distinctIncomingCounterparties) {

    public AccountActivityFeatures {
        if (outgoingTotalAmount == null || incomingTotalAmount == null) {
            throw new IllegalArgumentException("Account activity features cannot be null");
        }
        if (outgoingTransactionCount < 0 || incomingTransactionCount < 0 || outgoingTotalAmount.signum() < 0 || incomingTotalAmount.signum() < 0 || distinctIncomingCounterparties < 0 || distinctOutgoingCounterparties < 0) {
            throw new IllegalArgumentException("Account activity features must be greater than or equal to zero");
        }
    }
}
