package com.argus.riskengine.audit.model;

import com.argus.riskengine.users.model.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tools.jackson.databind.JsonNode;

import java.time.LocalDateTime;

@Entity
@Table(name = "audit_logs")
@Getter
@Setter
@NoArgsConstructor
public class AuditEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actor_user_id", updatable = false, nullable = true)
    private UserEntity actor;
    @Column(name = "action", updatable = false, nullable = false)
    private String action;
    @Column(name = "entity_type", updatable = false, nullable = false)
    private String entityType;
    @Column(name = "entity_id", updatable = false, nullable = false)
    private String entityId;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "details", updatable = false, nullable = false, columnDefinition = "json")
    private JsonNode details;
    @Column(name = "ip_address", updatable = false)
    private String ipAddress;
    @Column(name = "created_at", updatable = false, nullable = false, insertable = false)
    private LocalDateTime createdAt;
}
