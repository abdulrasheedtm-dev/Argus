package com.argus.riskengine.activity;

import java.util.List;

public record AccountSecurityActivitySnapshot(List<Integer> deviceIds, List<String> ipAddresses,
                                              List<ActivityTransactionRecord> transactions) {
}
