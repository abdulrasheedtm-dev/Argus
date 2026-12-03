package com.argus.riskengine.cases.model;

import com.argus.riskengine.common.enums.CasePriority;
import com.argus.riskengine.common.enums.CaseStatus;
import com.argus.riskengine.users.model.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "cases")
@Getter
@Setter
@NoArgsConstructor
public class CaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @Column(name = "case_reference", updatable = false, nullable = false, unique = true, length = 255)
    private String caseReference;
    @Column(name = "title", updatable = false, nullable = false, length = 255)
    private String title;
    @Column(name = "description", updatable = false, nullable = false)
    private String description;
    @Column(name = "status", nullable = false)
    @Enumerated(EnumType.STRING)
    private CaseStatus status = CaseStatus.OPEN;
    @Column(name = "priority", updatable = false, nullable = false)
    @Enumerated(EnumType.STRING)
    private CasePriority priority;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_to")
    private UserEntity assignedTo;
    @Column(name = "closed_at")
    private LocalDateTime closedAt;
    @Column(name = "created_at", updatable = false, nullable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;
    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
