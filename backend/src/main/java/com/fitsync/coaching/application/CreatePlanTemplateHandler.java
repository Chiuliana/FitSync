package com.fitsync.coaching.application;

import com.fitsync.coaching.domain.CoachId;
import com.fitsync.coaching.domain.CoachingErrors;
import com.fitsync.coaching.domain.ExerciseCatalog;
import com.fitsync.coaching.domain.ExerciseId;
import com.fitsync.coaching.domain.PlanTemplate;
import com.fitsync.coaching.domain.PlanTemplateBuilder;
import com.fitsync.coaching.domain.PlanTemplateRepository;
import com.fitsync.coaching.domain.Prescription;
import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;
import java.time.Clock;
import java.util.List;

/**
 * Creates a coach's plan template (FR-16). The request is a tree; it is handed, level by level, to the
 * {@link PlanTemplateBuilder} (Builder, pattern 1), which checks the structure. Then every exercise must be in
 * Training's catalogue. The first problem is returned and nothing is saved.
 */
public final class CreatePlanTemplateHandler
        implements CommandHandler<CreatePlanTemplateCommand, Result<PlanTemplateView>> {

    private final PlanTemplateRepository templates;
    private final ExerciseCatalog catalog;
    private final Clock clock;

    public CreatePlanTemplateHandler(PlanTemplateRepository templates, ExerciseCatalog catalog, Clock clock) {
        this.templates = templates;
        this.catalog = catalog;
        this.clock = clock;
    }

    @Override
    public Class<CreatePlanTemplateCommand> commandType() {
        return CreatePlanTemplateCommand.class;
    }

    @Override
    public Result<PlanTemplateView> handle(CreatePlanTemplateCommand command) {
        var builder = PlanTemplate.builder(new CoachId(command.coachId()), command.name(), clock.instant());
        for (var week : orEmpty(command.weeks())) {
            builder.week();
            for (var day : orEmpty(week == null ? null : week.days())) {
                builder.day(day == null ? null : day.name());
                for (var exercise : orEmpty(day == null ? null : day.exercises())) {
                    if (exercise == null || exercise.exerciseId() == null) {
                        return Result.failure(CoachingErrors.EXERCISE_UNKNOWN);
                    }
                    var prescription = Prescription.parse(exercise.sets(), exercise.minReps(), exercise.maxReps());
                    if (prescription instanceof Result.Failure<Prescription>(var error)) {
                        return Result.failure(error);
                    }
                    builder.exercise(new ExerciseId(exercise.exerciseId()), prescription.orElseThrow());
                }
            }
        }
        return builder.build().flatMap(this::withKnownExercises).map(template -> {
            templates.add(template);
            return PlanTemplateView.of(template);
        });
    }

    private Result<PlanTemplate> withKnownExercises(PlanTemplate template) {
        return catalog.unknownAmong(template.exerciseIds()).isEmpty()
                ? Result.success(template)
                : Result.failure(CoachingErrors.EXERCISE_UNKNOWN);
    }

    private static <T> List<T> orEmpty(List<T> parts) {
        return parts == null ? List.of() : parts;
    }
}
