package com.argus.riskengine.rules.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "rules")
@Getter
@Setter
@NoArgsConstructor
public class RuleEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @Column(name = "rule_code", nullable = false, unique = true, updatable = false)
    private String ruleCode;
    @Column(name = "rule_name", nullable = false, updatable = false)
    private String ruleName;
    @Column(name = "description", nullable = false, updatable = false)
    private String description;
    @Column(name = "enabled", nullable = false, updatable = true)
    private boolean enabled = true;
    @Column(name = "active_version_id", nullable = true)
    private Integer activeVersionId;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumns({@JoinColumn(name = "id", referencedColumnName = "rule_id", insertable = false, updatable = false), @JoinColumn(name = "active_version_id", referencedColumnName = "id", nullable = true, updatable = false, insertable = false)})
    private RuleVersionEntity activeVersion;
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
