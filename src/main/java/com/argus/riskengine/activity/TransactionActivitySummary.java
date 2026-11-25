package com.argus.riskengine.activity;

import java.math.BigDecimal;

public record TransactionActivitySummary(long transactionCount, BigDecimal totalAmount,
                                         long distinctCounterpartyCount) {
}
