package com.argus.riskengine.activity;

public record AccountActivitySnapshot(TransactionActivitySummary outgoingActivity,
                                      TransactionActivitySummary incomingActivity) {
}
