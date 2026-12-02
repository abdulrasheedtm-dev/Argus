package com.argus.riskengine.alerts.model;

import com.argus.riskengine.common.enums.AlertSeverity;
import com.argus.riskengine.common.enums.AlertStatus;
import com.argus.riskengine.decisions.model.DecisionEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "alerts")
@Getter
@Setter
@NoArgsConstructor
public class AlertEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decision_id", updatable = false, nullable = false, unique = true)
    private DecisionEntity decision;
    @Column(name = "severity", updatable = false, nullable = false)
    @Enumerated(EnumType.STRING)
    private AlertSeverity severity;
    @Column(name = "status", nullable = false)
    @Enumerated(EnumType.STRING)
    private AlertStatus status = AlertStatus.OPEN;
    @CreationTimestamp
    @Column(name = "created_at", updatable = false, nullable = false)
    private LocalDateTime createdAt;
    @Column(name = "updated_at", nullable = false)
    @UpdateTimestamp
    private LocalDateTime updatedAt;

}
