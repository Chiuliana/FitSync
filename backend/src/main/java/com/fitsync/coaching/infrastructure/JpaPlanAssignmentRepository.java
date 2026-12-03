package com.fitsync.coaching.infrastructure;

import com.fitsync.coaching.domain.AssignmentStatus;
import com.fitsync.coaching.domain.ClientId;
import com.fitsync.coaching.domain.CoachId;
import com.fitsync.coaching.domain.PlanAssignment;
import com.fitsync.coaching.domain.PlanAssignmentId;
import com.fitsync.coaching.domain.PlanAssignmentRepository;
import com.fitsync.coaching.domain.PlanTemplateId;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Adapter: implements the domain's {@link PlanAssignmentRepository} port with JPA and PostgreSQL (FR-17). */
@Component
class JpaPlanAssignmentRepository implements PlanAssignmentRepository {

    private final PlanAssignmentJpaRepository jpa;

    JpaPlanAssignmentRepository(PlanAssignmentJpaRepository jpa) {
        this.jpa = jpa;
    }

    /** Flushed at once, so a replaced plan is saved before its successor takes the client's one active place. */
    @Override
    @Transactional
    public void save(PlanAssignment assignment) {
        jpa.saveAndFlush(new PlanAssignmentJpaEntity(assignment.id().value(), assignment.coachId().value(),
                assignment.clientId().value(), assignment.templateCopyId().value(), assignment.startDate(),
                assignment.assignedAt(), assignment.status().name()));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PlanAssignment> findActiveByClient(ClientId client) {
        return jpa.findByClientIdAndStatus(client.value(), AssignmentStatus.ACTIVE.name())
                .map(row -> PlanAssignment.reconstitute(new PlanAssignmentId(row.getId()),
                        new CoachId(row.getCoachId()), new ClientId(row.getClientId()),
                        new PlanTemplateId(row.getTemplateCopyId()), row.getStartDate(), row.getAssignedAt(),
                        AssignmentStatus.valueOf(row.getStatus())));
    }
}
