package com.argus.riskengine.risk.model;

import com.argus.riskengine.activity.AccountActivitySnapshot;
import com.argus.riskengine.activity.AccountRelationshipSnapshot;
import com.argus.riskengine.activity.AccountSecurityActivitySnapshot;
import com.argus.riskengine.simulator.model.TransactionEvent;

public record RiskEvaluationContext(TransactionEvent transaction, AccountActivitySnapshot accountActivity,
                                    AccountRelationshipSnapshot relationshipActivity,
                                    AccountSecurityActivitySnapshot securityActivity,
                                    AccountActivitySnapshot recipientActivity) {

    public RiskEvaluationContext {
        if (transaction == null || accountActivity == null || relationshipActivity == null || securityActivity == null || recipientActivity == null) {
            throw new IllegalArgumentException("Evaluation context cannot be null");
        }
    }
}
