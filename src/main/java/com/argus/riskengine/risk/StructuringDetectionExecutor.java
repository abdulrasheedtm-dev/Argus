package com.argus.riskengine.risk;

import com.argus.riskengine.activity.ActivityTransactionRecord;
import com.argus.riskengine.risk.model.RiskEvaluationContext;
import com.argus.riskengine.risk.model.RiskSignal;
import com.argus.riskengine.risk.model.RiskSignalType;
import com.argus.riskengine.risk.model.RuleVersionSnapshot;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class StructuringDetectionExecutor implements RiskExecutor {
    @Override
    public RiskSignal evaluate(RiskEvaluationContext context, RuleVersionSnapshot ruleVersion) {
        if (context == null || ruleVersion == null || context.securityActivity() == null || context.securityActivity()
                                                                                                   .transactions() == null || context.relationshipActivity() == null || context.relationshipActivity()
                                                                                                                                                                               .senderAccountId() == null) {
            throw new IllegalStateException("Invalid evaluation configuration");
        }
        List<ActivityTransactionRecord> transactionRecordList = context.securityActivity()
                                                                       .transactions();

        long windowSeconds = RiskExecutorSupport.getLong(ruleVersion.configuration()
                                                                    .parameters(), "windowSeconds");
        BigDecimal lowerLimit = RiskExecutorSupport.getDecimal(ruleVersion.configuration()
                                                                          .parameters(), "lowerLimit");
        BigDecimal upperLimit = RiskExecutorSupport.getDecimal(ruleVersion.configuration()
                                                                          .parameters(), "upperLimit");
        long minCount = RiskExecutorSupport.getLong(ruleVersion.configuration()
                                                               .parameters(), "minCount");
        if (lowerLimit.compareTo(upperLimit) >= 0) {
            throw new IllegalStateException("Invalid evaluation configuration");
        }
        long count = transactionRecordList.stream()
                                          .filter(transactionRecord -> transactionRecord.accountId()
                                                                                        .equals(context.transaction()
                                                                                                       .accountId()) && transactionRecord.amount()
                                                                                                                                         .compareTo(lowerLimit) >= 0 && transactionRecord.amount()
                                                                                                                                                                                         .compareTo(upperLimit) < 0)
                                          .count();
        Map<String, Object> evidence = new HashMap<>();
        evidence.put("minimumCount", minCount);
        evidence.put("reachedCount", count);
        evidence.put("windowSeconds", windowSeconds);
        evidence.put("allowedLowerLimit", lowerLimit);
        evidence.put("allowedUpperLimit", upperLimit);
        if (count >= minCount) {
            return RiskExecutorSupport.triggered(ruleVersion, RiskSignalType.STRUCTURING, ruleVersion.configuration()
                                                                                                     .parameters(), evidence);
        } else {
            return RiskExecutorSupport.notTriggered(ruleVersion, RiskSignalType.STRUCTURING);
        }

    }

    @Override
    public RiskSignalType supportedType() {
        return RiskSignalType.STRUCTURING;
    }
}
