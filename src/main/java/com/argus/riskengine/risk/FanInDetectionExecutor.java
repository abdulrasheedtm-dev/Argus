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
public class FanInDetectionExecutor implements RiskExecutor {
    @Override
    public RiskSignal evaluate(RiskEvaluationContext context, RuleVersionSnapshot ruleVersion) {

        if (context == null || ruleVersion == null || context.recipientActivity() == null || context.recipientActivity()
                                                                                                    .incomingActivity() == null) {
            throw new IllegalStateException("Invalid evaluation configuration");
        }
        AccountActivitySnapshot activitySnapshot = context.recipientActivity();
        TransactionActivitySummary activitySummary = activitySnapshot.incomingActivity();
        long windowSeconds = RiskExecutorSupport.getLong(ruleVersion.configuration()
                                                                    .parameters(), "windowSeconds");
        long maxSenders = RiskExecutorSupport.getLong(ruleVersion.configuration()
                                                                 .parameters(), "maxSenders");
        Map<String, Object> evidence = new HashMap<>();
        evidence.put("maximumSenderCount", maxSenders);
        evidence.put("reachedSenderCount", activitySummary.distinctCounterpartyCount());
        evidence.put("windowSeconds", windowSeconds);
        if (activitySummary.distinctCounterpartyCount() >= maxSenders) {
            return RiskExecutorSupport.triggered(ruleVersion, RiskSignalType.FAN_IN, ruleVersion.configuration()
                                                                                                .parameters(), evidence);
        } else {
            return RiskExecutorSupport.notTriggered(ruleVersion, RiskSignalType.FAN_IN);
        }
    }

    @Override
    public RiskSignalType supportedType() {
        return RiskSignalType.FAN_IN;
    }
}
