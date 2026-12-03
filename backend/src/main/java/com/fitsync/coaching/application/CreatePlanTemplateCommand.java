package com.fitsync.coaching.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.util.List;
import java.util.UUID;

/** Creates a plan template for the coach, the whole tree at once (FR-16). */
public record CreatePlanTemplateCommand(UUID coachId, String name, List<Week> weeks)
        implements Command<Result<PlanTemplateView>> {

    public record Week(List<Day> days) {
    }

    public record Day(String name, List<Exercise> exercises) {
    }

    /** {@code maxReps} left out means fixed reps ({@code minReps}). */
    public record Exercise(UUID exerciseId, Integer sets, Integer minReps, Integer maxReps) {
    }
}
