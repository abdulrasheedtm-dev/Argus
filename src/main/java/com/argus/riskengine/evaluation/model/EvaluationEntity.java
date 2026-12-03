package com.argus.riskengine.evaluation.model;

import com.argus.riskengine.common.enums.EvaluationStatus;
import com.argus.riskengine.users.model.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "eval_runs")
@Getter
@Setter
@NoArgsConstructor
public class EvaluationEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @Column(name = "run_name", updatable = false, nullable = false, length = 100)
    private String runName;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "started_by", updatable = false, nullable = false)
    private UserEntity startedBy;
    @Column(name = "total_evaluated", updatable = false, nullable = false)
    private Integer totalEvaluated;
    @Column(name = "true_positives", updatable = false, nullable = false)
    private Integer truePositive;
    @Column(name = "true_negatives", updatable = false, nullable = false)
    private Integer trueNegative;
    @Column(name = "false_positives", updatable = false, nullable = false)
    private Integer falsePositive;
    @Column(name = "false_negatives", updatable = false, nullable = false)
    private Integer falseNegative;
    @Column(name = "precision_score", updatable = false, precision = 7, scale = 4)
    private BigDecimal precisionScore;
    @Column(name = "recall", updatable = false, precision = 7, scale = 4)
    private BigDecimal recall;
    @Column(name = "false_positive_rate", updatable = false, precision = 7, scale = 4)
    private BigDecimal falsePositiveRate;
    @Column(name = "false_negative_rate", updatable = false, precision = 7, scale = 4)
    private BigDecimal falseNegativeRate;
    @Column(name = "started_at", updatable = false, nullable = false)
    private LocalDateTime startedAt;
    @Column(name = "completed_at", updatable = false, nullable = false)
    private LocalDateTime completedAt;
    @Column(name = "status", updatable = false, nullable = false)
    private EvaluationStatus status;
}
