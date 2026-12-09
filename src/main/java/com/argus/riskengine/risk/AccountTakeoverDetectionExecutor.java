package com.argus.riskengine.risk;

import com.argus.riskengine.activity.ActivityTransactionRecord;
import com.argus.riskengine.risk.model.RiskEvaluationContext;
import com.argus.riskengine.risk.model.RiskSignal;
import com.argus.riskengine.risk.model.RiskSignalType;
import com.argus.riskengine.risk.model.RuleVersionSnapshot;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;

@Component
public class AccountTakeoverDetectionExecutor implements RiskExecutor {
    @Override
    public RiskSignal evaluate(RiskEvaluationContext context, RuleVersionSnapshot ruleVersion) {
        if (context == null || ruleVersion == null || context.securityActivity() == null || context.securityActivity()
                                                                                                   .transactions() == null || context.transaction() == null || context.transaction()
                                                                                                                                                                      .deviceId() == null || context.transaction()
                                                                                                                                                                                                    .ipAddress() == null) {
            throw new IllegalStateException("Invalid evaluation configuration");
        }
        long windowSeconds = RiskExecutorSupport.getLong(ruleVersion.configuration()
                                                                    .parameters(), "windowSeconds");
        BigDecimal minAmount = RiskExecutorSupport.getDecimal(ruleVersion.configuration()
                                                                         .parameters(), "minAmount");

        List<ActivityTransactionRecord> transactionRecordList = context.securityActivity()
                                                                       .transactions()
                                                                       .stream()
                                                                       .filter(transactionRecord -> transactionRecord.accountId()
                                                                                                                     .equals(context.transaction()
                                                                                                                                    .accountId()) && !transactionRecord.transactionId()
                                                                                                                                                                       .equals(context.transaction()
                                                                                                                                                                                      .transactionId()))
                                                                       .toList();
        boolean newDevice = false;
        boolean newIpAddress = false;
        long deviceCount = transactionRecordList.stream()
                                                .filter(transactionRecord -> transactionRecord.deviceId() != null && transactionRecord.deviceId()
                                                                                                                                      .equals(context.transaction()
                                                                                                                                                     .deviceId()))
                                                .count();
        if (deviceCount <= 0) {
            newDevice = true;
        }
        long ipAddressCount = transactionRecordList.stream()
                                                   .filter(transactionRecord -> transactionRecord.ipAddress() != null && transactionRecord.ipAddress()
                                                                                                                                          .equals(context.transaction()
                                                                                                                                                         .ipAddress()))
                                                   .count();
        if (ipAddressCount <= 0) {
            newIpAddress = true;
        }
        Map<String, Object> evidence = new HashMap<>();
        evidence.put("windowSeconds", windowSeconds);
        evidence.put("minAmount", minAmount);
        evidence.put("newDevice", newDevice);
        evidence.put("newIpAddress", newIpAddress);
        evidence.put("transactionAmount", context.transaction()
                                                 .amount());
        if ((newDevice || newIpAddress) && context.transaction()
                                                  .amount()
                                                  .compareTo(minAmount) >= 0) {
            return RiskExecutorSupport.triggered(ruleVersion, RiskSignalType.ACCOUNT_TAKEOVER, ruleVersion.configuration()
                                                                                                          .parameters(), evidence);
        } else {
            return RiskExecutorSupport.notTriggered(ruleVersion, RiskSignalType.ACCOUNT_TAKEOVER);
        }
    }

    @Override
    public RiskSignalType supportedType() {
        return RiskSignalType.ACCOUNT_TAKEOVER;
    }
}
