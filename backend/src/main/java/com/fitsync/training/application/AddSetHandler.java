package com.fitsync.training.application;

import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;
import com.fitsync.training.domain.ExerciseRepository;
import com.fitsync.training.domain.SessionExerciseId;
import com.fitsync.training.domain.SetEntry;
import com.fitsync.training.domain.SetValidationContext;
import com.fitsync.training.domain.SetValidationHandler;
import com.fitsync.training.domain.TrainingErrors;
import com.fitsync.training.domain.WorkoutSession;
import com.fitsync.training.domain.WorkoutSessionRepository;

/**
 * Logs a set (FR-05). In order, and the first problem is the answer:
 * <ol>
 *   <li>the typed values become a {@link SetEntry} (reps, weight, RPE rule);</li>
 *   <li>the workout is loaded for change, only if it is the client's;</li>
 *   <li>the set passes the validation chain (pattern 14) with its exercise and the sets already logged;</li>
 *   <li>the session adds it (it refuses when the workout is completed), and the session is saved.</li>
 * </ol>
 */
public final class AddSetHandler implements CommandHandler<AddSetCommand, Result<WorkoutView>> {

    private final WorkoutSessionRepository sessions;
    private final ExerciseRepository exercises;
    private final SetValidationHandler validation;

    public AddSetHandler(WorkoutSessionRepository sessions, ExerciseRepository exercises,
                         SetValidationHandler validation) {
        this.sessions = sessions;
        this.exercises = exercises;
        this.validation = validation;
    }

    @Override
    public Class<AddSetCommand> commandType() {
        return AddSetCommand.class;
    }

    @Override
    public Result<WorkoutView> handle(AddSetCommand command) {
        return SetEntry.parse(command.reps(), command.weightKg(), command.rpe(), command.warmup())
                .flatMap(set -> OwnedWorkouts.toChange(sessions, command.clientId(), command.workoutId())
                        .flatMap(session -> addValidatedSet(session, command, set)));
    }

    private Result<WorkoutView> addValidatedSet(WorkoutSession session, AddSetCommand command, SetEntry set) {
        if (command.sessionExerciseId() == null) {
            return Result.failure(TrainingErrors.SESSION_EXERCISE_NOT_FOUND);
        }
        var target = new SessionExerciseId(command.sessionExerciseId());
        return session.findExercise(target)
                .map(sessionExercise -> {
                    // The row has a foreign key to the catalogue, so its exercise always exists.
                    var exercise = exercises.findById(sessionExercise.exerciseId()).orElseThrow();
                    return validation.validate(set, SetValidationContext.forNewSet(exercise, sessionExercise))
                            .flatMap(valid -> session.addSet(target, valid))
                            .map(_ -> {
                                sessions.save(session);
                                return WorkoutView.of(session);
                            });
                })
                .orElseGet(() -> Result.failure(TrainingErrors.SESSION_EXERCISE_NOT_FOUND));
    }
}
