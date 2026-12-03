package com.argus.riskengine.groundtruth.model;

import com.argus.riskengine.common.enums.ActualOutcome;
import com.argus.riskengine.decisions.model.DecisionEntity;
import com.argus.riskengine.users.model.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "ground_truth")
@Getter
@Setter
@NoArgsConstructor
public class GroundTruthEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decision_id", updatable = false, nullable = false, unique = true)
    private DecisionEntity decision;
    @Column(name = "actual_outcome", updatable = false, nullable = false)
    @Enumerated(EnumType.STRING)
    private ActualOutcome actualOutcome;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "verified_by", updatable = false, nullable = false)
    private UserEntity verifiedBy;
    @Column(name = "verification_source", updatable = false, nullable = false, length = 255)
    private String verificationSource;
    @Column(name = "notes", updatable = false)
    private String notes;
    @Column(name = "verified_at", updatable = false, nullable = false)
    private LocalDateTime verifiedAt;
    @Column(name = "created_at", updatable = false, nullable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;
}
