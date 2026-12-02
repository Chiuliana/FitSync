package com.fitsync.training.application;

import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;
import com.fitsync.training.domain.ExerciseRepository;
import com.fitsync.training.domain.SetEntry;
import com.fitsync.training.domain.SetEntryId;
import com.fitsync.training.domain.SetValidationContext;
import com.fitsync.training.domain.SetValidationHandler;
import com.fitsync.training.domain.TrainingErrors;
import com.fitsync.training.domain.WorkoutSession;
import com.fitsync.training.domain.WorkoutSessionRepository;

/**
 * Changes a set's values (FR-07), with the same checks as logging a new set (FR-05). In order, and the first problem
 * is the answer:
 * <ol>
 *   <li>the typed values become a {@link SetEntry} (reps, weight, RPE rule);</li>
 *   <li>the workout is loaded for change, only if it is the client's, and the set must be in it;</li>
 *   <li>the new values pass the validation chain (pattern 14), compared with the other sets of the exercise but not
 *       with the set's own old version;</li>
 *   <li>the session makes the change through a {@code EditSetLogCommand} (pattern 13), and the session is saved.</li>
 * </ol>
 */
public final class EditSetHandler implements CommandHandler<EditSetCommand, Result<WorkoutView>> {

    private final WorkoutSessionRepository sessions;
    private final ExerciseRepository exercises;
    private final SetValidationHandler validation;

    public EditSetHandler(WorkoutSessionRepository sessions, ExerciseRepository exercises,
                          SetValidationHandler validation) {
        this.sessions = sessions;
        this.exercises = exercises;
        this.validation = validation;
    }

    @Override
    public Class<EditSetCommand> commandType() {
        return EditSetCommand.class;
    }

    @Override
    public Result<WorkoutView> handle(EditSetCommand command) {
        return SetEntry.parse(command.reps(), command.weightKg(), command.rpe(), command.warmup())
                .flatMap(newValues -> OwnedWorkouts.toChange(sessions, command.clientId(), command.workoutId())
                        .flatMap(session -> editValidatedSet(session, new SetEntryId(command.setId()), newValues)));
    }

    private Result<WorkoutView> editValidatedSet(WorkoutSession session, SetEntryId setId, SetEntry newValues) {
        return session.findExerciseOfSet(setId)
                .map(sessionExercise -> {
                    // The row has a foreign key to the catalogue, so its exercise always exists.
                    var exercise = exercises.findById(sessionExercise.exerciseId()).orElseThrow();
                    var context = SetValidationContext.forEditedSet(exercise, sessionExercise, setId);
                    return validation.validate(newValues, context)
                            .flatMap(valid -> session.editSet(setId, valid))
                            .map(_ -> {
                                sessions.save(session);
                                return WorkoutView.of(session);
                            });
                })
                .orElseGet(() -> Result.failure(TrainingErrors.SET_NOT_FOUND));
    }
}
