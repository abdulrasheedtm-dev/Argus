package com.argus.riskengine.rules.mapper;

import com.argus.riskengine.rules.dto.RuleResponse;
import com.argus.riskengine.rules.model.RuleEntity;
import org.springframework.stereotype.Component;

@Component
public class RuleResponseMapper {

    public RuleResponse mapRule(RuleEntity rule) {
        if (rule == null) {
            throw new IllegalArgumentException("Invalid rule");
        }
        Integer activeVersion = rule.getActiveVersion() == null ? null : rule.getActiveVersion()
                                                                             .getVersion();
        return new RuleResponse(rule.getId(), rule.getRuleCode(), rule.getRuleName(), rule.getDescription(), rule.isEnabled(), activeVersion, rule.getCreatedAt(), rule.getUpdatedAt());
    }
}
