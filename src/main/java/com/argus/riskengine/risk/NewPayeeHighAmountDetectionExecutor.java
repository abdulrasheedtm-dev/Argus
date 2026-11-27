package com.argus.riskengine.risk;

import com.argus.riskengine.risk.model.RiskEvaluationContext;
import com.argus.riskengine.risk.model.RiskSignal;
import com.argus.riskengine.risk.model.RiskSignalType;
import com.argus.riskengine.risk.model.RuleVersionSnapshot;
import org.springframework.stereotype.Component;

@Component
public class NewPayeeHighAmountDetectionExecutor implements RiskExecutor {
    @Override
    public RiskSignal evaluate(RiskEvaluationContext context, RuleVersionSnapshot ruleVersion) {
        return null;
    }

    @Override
    public RiskSignalType supportedType() {
        return RiskSignalType.NEW_PAYEE_HIGH_AMOUNT;
    }
}
