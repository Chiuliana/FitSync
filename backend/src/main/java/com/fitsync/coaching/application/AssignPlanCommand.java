package com.fitsync.coaching.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Assigns a copy of one of the coach's templates to one of their clients, personalised (FR-17).
 *
 * @param startDate when the plan starts; left out means today
 * @param changes   the exercises personalised for this client, named by their id in the template
 */
public record AssignPlanCommand(UUID coachId, UUID templateId, UUID clientId, LocalDate startDate,
                                List<Change> changes) implements Command<Result<PlanAssignmentView>> {

    /** Another prescription for one exercise of the template, for this client only. */
    public record Change(UUID planExerciseId, Integer sets, Integer minReps, Integer maxReps) {
    }
}
