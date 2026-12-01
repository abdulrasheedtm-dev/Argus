package com.argus.riskengine.decisions.mapper;

import com.argus.riskengine.decisions.dto.DecisionRuleResultResponse;
import com.argus.riskengine.decisions.model.DecisionRuleResultEntity;
import com.argus.riskengine.rules.model.RuleEntity;
import com.argus.riskengine.rules.model.RuleVersionEntity;
import org.springframework.stereotype.Component;

@Component
public class DecisionRuleResultResponseMapper {

    public DecisionRuleResultResponse mapRuleResults(DecisionRuleResultEntity ruleResultEntity) {
        if (ruleResultEntity == null) {
            throw new IllegalArgumentException("Invalid rule result");
        }
        RuleVersionEntity versionEntity = ruleResultEntity.getRuleVersion();
        RuleEntity ruleEntity = versionEntity.getRule();
        return new DecisionRuleResultResponse(ruleResultEntity.getId(), versionEntity.getId(), ruleEntity.getRuleCode(), versionEntity.getVersion(), ruleResultEntity.isTriggered(), ruleResultEntity.getContributionScore(), ruleResultEntity.getEvaluationDetails());
    }
}
