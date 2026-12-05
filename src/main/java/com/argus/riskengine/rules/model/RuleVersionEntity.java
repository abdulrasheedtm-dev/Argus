package com.argus.riskengine.rules.model;

import com.argus.riskengine.users.model.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tools.jackson.databind.JsonNode;

import java.time.LocalDateTime;

@Entity
@Table(name = "rule_versions")
@Getter
@Setter
@NoArgsConstructor
public class RuleVersionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @JoinColumn(name = "rule_id", nullable = false, updatable = false)
    @ManyToOne(fetch = FetchType.LAZY)
    private RuleEntity rule;
    @Column(name = "version", nullable = false, updatable = false)
    private Integer version;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "configuration", nullable = false, updatable = false, columnDefinition = "json")
    private JsonNode configuration;
    @JoinColumn(name = "created_by", nullable = false, updatable = false)
    @ManyToOne(fetch = FetchType.LAZY)
    private UserEntity createdBy;
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
