package com.argus.riskengine.risk;

import com.argus.riskengine.risk.model.RiskEvaluationContext;
import com.argus.riskengine.risk.model.RiskSignal;
import com.argus.riskengine.risk.model.RiskSignalType;
import com.argus.riskengine.risk.model.RuleVersionSnapshot;

public interface RiskExecutor {
    RiskSignal evaluate(RiskEvaluationContext context, RuleVersionSnapshot ruleVersion);

    RiskSignalType supportedType();
}
