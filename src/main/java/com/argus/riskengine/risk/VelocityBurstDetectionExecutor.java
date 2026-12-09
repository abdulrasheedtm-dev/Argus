package com.argus.riskengine.risk;

import com.argus.riskengine.activity.AccountActivitySnapshot;
import com.argus.riskengine.activity.TransactionActivitySummary;
import com.argus.riskengine.risk.model.RiskEvaluationContext;
import com.argus.riskengine.risk.model.RiskSignal;
import com.argus.riskengine.risk.model.RiskSignalType;
import com.argus.riskengine.risk.model.RuleVersionSnapshot;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
public class VelocityBurstDetectionExecutor implements RiskExecutor {
    @Override
    public RiskSignal evaluate(RiskEvaluationContext context, RuleVersionSnapshot ruleVersion) {
        if (context == null || ruleVersion == null || context.accountActivity() == null || context.accountActivity()
                                                                                                  .outgoingActivity() == null) {
            throw new IllegalStateException("Invalid evaluation configuration");
        }
        AccountActivitySnapshot activitySnapshot = context.accountActivity();
        TransactionActivitySummary activitySummary = activitySnapshot.outgoingActivity();
        long windowSeconds = RiskExecutorSupport.getLong(ruleVersion.configuration()
                                                                    .parameters(), "windowSeconds");
        long maxTransaction = RiskExecutorSupport.getLong(ruleVersion.configuration()
                                                                     .parameters(), "maxTransactions");
        Map<String, Object> evidence = new HashMap<>();
        evidence.put("maximumTransactionCount", maxTransaction);
        evidence.put("reachedTransactionCount", activitySummary.transactionCount());
        evidence.put("windowSeconds", windowSeconds);
        if (activitySummary.transactionCount() >= maxTransaction) {
            return RiskExecutorSupport.triggered(ruleVersion, RiskSignalType.VELOCITY_BURST, ruleVersion.configuration()
                                                                                                        .parameters(), evidence);
        } else {
            return RiskExecutorSupport.notTriggered(ruleVersion, RiskSignalType.VELOCITY_BURST);
        }
    }

    @Override
    public RiskSignalType supportedType() {
        return RiskSignalType.VELOCITY_BURST;
    }
}
