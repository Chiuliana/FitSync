package com.fitsync.coaching.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** One row of {@code coaching.plan_assignment} (FR-17). */
@Entity
@Table(name = "plan_assignment", schema = "coaching")
class PlanAssignmentJpaEntity {

    @Id
    private UUID id;

    @Column(name = "coach_id", nullable = false)
    private UUID coachId;

    @Column(name = "client_id", nullable = false)
    private UUID clientId;

    @Column(name = "template_copy_id", nullable = false, unique = true)
    private UUID templateCopyId;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "assigned_at", nullable = false)
    private Instant assignedAt;

    @Column(nullable = false, length = 10)
    private String status;

    /** Required by JPA. */
    protected PlanAssignmentJpaEntity() {
    }

    PlanAssignmentJpaEntity(UUID id, UUID coachId, UUID clientId, UUID templateCopyId, LocalDate startDate,
                            Instant assignedAt, String status) {
        this.id = id;
        this.coachId = coachId;
        this.clientId = clientId;
        this.templateCopyId = templateCopyId;
        this.startDate = startDate;
        this.assignedAt = assignedAt;
        this.status = status;
    }

    UUID getId() {
        return id;
    }

    UUID getCoachId() {
        return coachId;
    }

    UUID getClientId() {
        return clientId;
    }

    UUID getTemplateCopyId() {
        return templateCopyId;
    }

    LocalDate getStartDate() {
        return startDate;
    }

    Instant getAssignedAt() {
        return assignedAt;
    }

    String getStatus() {
        return status;
    }
}
