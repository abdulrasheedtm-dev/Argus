package com.argus.riskengine.activity;

import java.math.BigDecimal;

public record AccountRelationshipSnapshot(Integer senderAccountId, Integer recipientAccountId, long transactionCount,
                                          BigDecimal totalAmount) {
}
