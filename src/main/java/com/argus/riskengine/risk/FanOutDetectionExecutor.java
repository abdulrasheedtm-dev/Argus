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
public class FanOutDetectionExecutor implements RiskExecutor {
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
        long maxRecipients = RiskExecutorSupport.getLong(ruleVersion.configuration()
                                                                    .parameters(), "maxRecipients");
        Map<String, Object> evidence = new HashMap<>();
        evidence.put("maximumRecipientCount", maxRecipients);
        evidence.put("reachedRecipientCount", activitySummary.distinctCounterpartyCount());
        evidence.put("windowSeconds", windowSeconds);
        if (activitySummary.distinctCounterpartyCount() >= maxRecipients) {
            return RiskExecutorSupport.triggered(ruleVersion, RiskSignalType.FAN_OUT, ruleVersion.configuration()
                                                                                                 .parameters(), evidence);
        } else {
            return RiskExecutorSupport.notTriggered(ruleVersion, RiskSignalType.FAN_OUT);
        }
    }

    @Override
    public RiskSignalType supportedType() {
        return RiskSignalType.FAN_OUT;
    }
}
