package com.argus.riskengine.features.model;

public record RiskFeatureSet(AccountActivityFeatures activityFeatures, RelationshipFeatures relationshipFeatures,
                             AccountSecurityFeatures securityFeatures) {

    public RiskFeatureSet {
        if (activityFeatures == null || relationshipFeatures == null || securityFeatures == null) {
            throw new IllegalArgumentException("Risk feature set cannot be null");
        }
    }
}
