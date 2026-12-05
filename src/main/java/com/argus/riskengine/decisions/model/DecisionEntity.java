package com.argus.riskengine.decisions.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "decisions", uniqueConstraints = {@UniqueConstraint(name = "uc_decision_source", columnNames = {"source_system", "transaction_id"})})
@Getter
@Setter
@NoArgsConstructor
public class DecisionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @Column(name = "source_system", updatable = false, nullable = false, length = 100)
    private String sourceSystem;
    @Column(name = "transaction_id", updatable = false, nullable = false, length = 255)
    private String transactionId;
    @Column(name = "sender_id", updatable = false, nullable = false)
    private String senderId;
    @Column(name = "receiver_id", updatable = false, nullable = false)
    private String receiverId;
    @Column(name = "amount", updatable = false, nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;
    @Column(name = "currency", updatable = false, nullable = false, length = 3)
    private String currency;
    @Column(name = "transaction_timestamp", updatable = false, nullable = false)
    private LocalDateTime transactionTimestamp;
    @Column(name = "risk_score", updatable = false, nullable = false)
    private Integer riskScore;
    @Column(name = "decision", updatable = false, nullable = false)
    @Enumerated(EnumType.STRING)
    private DecisionOutcome decision;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "decision_reasons", updatable = false, nullable = false, columnDefinition = "json")
    private JsonNode decisionReasons;
    @Column(name = "decision_timestamp", updatable = false, nullable = false)
    private LocalDateTime decisionTimestamp;

}
