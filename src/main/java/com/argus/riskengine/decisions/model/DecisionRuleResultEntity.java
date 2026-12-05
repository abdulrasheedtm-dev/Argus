package com.argus.riskengine.decisions.model;

import com.argus.riskengine.rules.model.RuleVersionEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tools.jackson.databind.JsonNode;

@Entity
@Table(name = "decision_rule_results", uniqueConstraints = {@UniqueConstraint(name = "uc_decision_rules_results", columnNames = {"decision_id", "rule_version_id"})})
@Getter
@Setter
@NoArgsConstructor
public class DecisionRuleResultEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decision_id", updatable = false, nullable = false)
    private DecisionEntity decision;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rule_version_id", updatable = false, nullable = false)
    private RuleVersionEntity ruleVersion;
    @Column(name = "triggered", updatable = false, nullable = false)
    private boolean triggered;
    @Column(name = "contribution_score", updatable = false, nullable = false)
    private Integer contributionScore;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "evaluation_details", updatable = false, nullable = false, columnDefinition = "json")
    private JsonNode evaluationDetails;

}
