package com.argus.riskengine.cases.model;

import com.argus.riskengine.alerts.model.AlertEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "case_alerts", uniqueConstraints = {@UniqueConstraint(name = "uc_case_alerts", columnNames = {"case_id", "alert_id"})})
@Getter
@Setter
@NoArgsConstructor
public class CaseAlertEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_id", nullable = false, updatable = false)
    private CaseEntity caseEntity;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "alert_id", nullable = false, updatable = false, unique = true)
    private AlertEntity alert;
}
