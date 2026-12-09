package com.argus.riskengine.risk;

import com.argus.riskengine.risk.model.RiskEvaluationContext;
import com.argus.riskengine.risk.model.RiskSignal;
import com.argus.riskengine.risk.model.RiskSignalType;
import com.argus.riskengine.risk.model.RuleVersionSnapshot;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Component
public class NewPayeeHighAmountDetectionExecutor implements RiskExecutor {
    @Override
    public RiskSignal evaluate(RiskEvaluationContext context, RuleVersionSnapshot ruleVersion) {
        if (context == null || ruleVersion == null || context.relationshipActivity() == null) {
            throw new IllegalStateException("Invalid evaluation configuration");
        }
        long windowSeconds = RiskExecutorSupport.getLong(ruleVersion.configuration()
                                                                    .parameters(), "windowSeconds");
        BigDecimal amountThreshold = RiskExecutorSupport.getDecimal(ruleVersion.configuration()
                                                                               .parameters(), "amountThreshold");
        Map<String, Object> evidence = new HashMap<>();
        evidence.put("windowSeconds", windowSeconds);
        evidence.put("amountThreshold", amountThreshold);
        evidence.put("amountReached", context.transaction()
                                             .amount());
        evidence.put("transactionCount", context.relationshipActivity()
                                                .transactionCount());
        if (context.relationshipActivity()
                   .transactionCount() <= 1 && context.transaction()
                                                      .amount()
                                                      .compareTo(amountThreshold) >= 0) {
            return RiskExecutorSupport.triggered(ruleVersion, RiskSignalType.NEW_PAYEE_HIGH_AMOUNT, ruleVersion.configuration()
                                                                                                               .parameters(), evidence);
        } else {
            return RiskExecutorSupport.notTriggered(ruleVersion, RiskSignalType.NEW_PAYEE_HIGH_AMOUNT);
        }
    }

    @Override
    public RiskSignalType supportedType() {
        return RiskSignalType.NEW_PAYEE_HIGH_AMOUNT;
    }
}
