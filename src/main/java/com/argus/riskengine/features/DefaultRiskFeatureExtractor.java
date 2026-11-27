package com.argus.riskengine.features;

import com.argus.riskengine.activity.AccountActivitySnapshot;
import com.argus.riskengine.activity.AccountRelationshipSnapshot;
import com.argus.riskengine.activity.AccountSecurityActivitySnapshot;
import com.argus.riskengine.features.model.AccountActivityFeatures;
import com.argus.riskengine.features.model.AccountSecurityFeatures;
import com.argus.riskengine.features.model.RelationshipFeatures;
import com.argus.riskengine.features.model.RiskFeatureSet;
import com.argus.riskengine.risk.model.RiskEvaluationContext;
import org.springframework.stereotype.Component;

@Component
public class DefaultRiskFeatureExtractor implements RiskFeatureExtractor {
    @Override
    public RiskFeatureSet extract(RiskEvaluationContext evaluationContext) {
        if (evaluationContext == null) {
            throw new IllegalArgumentException("Invalid evaluation context");
        }
        AccountActivitySnapshot activitySnapshot = evaluationContext.accountActivity();
        AccountRelationshipSnapshot relationshipSnapshot = evaluationContext.relationshipActivity();
        AccountSecurityActivitySnapshot securityActivitySnapshot = evaluationContext.securityActivity();

        if (activitySnapshot == null || relationshipSnapshot == null || securityActivitySnapshot == null) {
            throw new IllegalArgumentException("Invalid evaluation context");
        }
        var incoming = activitySnapshot.incomingActivity();
        var outgoing = activitySnapshot.outgoingActivity();
        if (outgoing == null || incoming == null) {
            throw new IllegalArgumentException("Invalid account activity");
        }
        if (relationshipSnapshot.totalAmount() == null || relationshipSnapshot.transactionCount() < 0 || relationshipSnapshot.totalAmount()
                                                                                                                             .signum() < 0 || relationshipSnapshot.recipientAccountId() <= 0 || relationshipSnapshot.senderAccountId() <= 0) {
            throw new IllegalArgumentException("Invalid relationship snapshot");
        }
        AccountActivityFeatures accountActivityFeatures = new AccountActivityFeatures(outgoing.transactionCount(), outgoing.totalAmount(), incoming.transactionCount(), incoming.totalAmount(), outgoing.distinctCounterpartyCount(), incoming.distinctCounterpartyCount());
        AccountSecurityFeatures securityFeatures = new AccountSecurityFeatures(securityActivitySnapshot.deviceIds(), securityActivitySnapshot.ipAddresses());
        RelationshipFeatures relationshipFeatures = new RelationshipFeatures(relationshipSnapshot.transactionCount(), relationshipSnapshot.totalAmount());

        return new RiskFeatureSet(accountActivityFeatures, relationshipFeatures, securityFeatures);

    }
}
