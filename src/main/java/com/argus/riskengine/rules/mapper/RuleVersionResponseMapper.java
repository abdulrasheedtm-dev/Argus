package com.argus.riskengine.rules.mapper;

import com.argus.riskengine.rules.dto.RuleVersionResponse;
import com.argus.riskengine.rules.model.RuleVersionEntity;
import org.springframework.stereotype.Component;

@Component
public class RuleVersionResponseMapper {

    public RuleVersionResponse mapRuleVersion(RuleVersionEntity ruleVersion) {
        if (ruleVersion == null) {
            throw new IllegalArgumentException("Invalid rule version");
        }
        if (ruleVersion.getRule() == null || ruleVersion.getCreatedBy() == null) {
            throw new IllegalStateException("Invalid rule version relationship");
        }
        return new RuleVersionResponse(ruleVersion.getId(), ruleVersion.getRule()
                                                                       .getId(), ruleVersion.getRule()
                                                                                            .getRuleCode(), ruleVersion.getConfiguration(), ruleVersion.getVersion(), ruleVersion.getCreatedBy()
                                                                                                                                                                                 .getId(), ruleVersion.getCreatedAt());
    }
}
