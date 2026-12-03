package com.argus.riskengine.cases.model;

import com.argus.riskengine.common.enums.CaseEventType;
import com.argus.riskengine.users.model.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "case_events")
@Getter
@Setter
@NoArgsConstructor
public class CaseEventEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_id", nullable = false, updatable = false)
    private CaseEntity caseEntity;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actor_user_id", nullable = false)
    private UserEntity actor;
    @Column(name = "event_type", updatable = false, nullable = false)
    @Enumerated(EnumType.STRING)
    private CaseEventType eventType;
    @Column(name = "event_description", updatable = false, nullable = false)
    private String eventDescription;
    @Column(name = "created_at", updatable = false, nullable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;
}
