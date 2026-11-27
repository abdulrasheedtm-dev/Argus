package com.argus.riskengine.features;

import com.argus.riskengine.features.model.RiskFeatureSet;
import com.argus.riskengine.risk.model.RiskEvaluationContext;

public interface RiskFeatureExtractor {
    RiskFeatureSet extract(RiskEvaluationContext evaluationContext);
}
