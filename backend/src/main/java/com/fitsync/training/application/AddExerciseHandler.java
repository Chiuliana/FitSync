package com.fitsync.training.application;

import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.ExerciseRepository;
import com.fitsync.training.domain.TrainingErrors;
import com.fitsync.training.domain.WorkoutSessionRepository;

/** Adds a catalogue exercise to a workout (FR-05); the workout must be the client's and still in progress. */
public final class AddExerciseHandler implements CommandHandler<AddExerciseCommand, Result<WorkoutView>> {

    private final WorkoutSessionRepository sessions;
    private final ExerciseRepository exercises;

    public AddExerciseHandler(WorkoutSessionRepository sessions, ExerciseRepository exercises) {
        this.sessions = sessions;
        this.exercises = exercises;
    }

    @Override
    public Class<AddExerciseCommand> commandType() {
        return AddExerciseCommand.class;
    }

    @Override
    public Result<WorkoutView> handle(AddExerciseCommand command) {
        if (command.exerciseId() == null || exercises.findById(new ExerciseId(command.exerciseId())).isEmpty()) {
            return Result.failure(TrainingErrors.EXERCISE_NOT_FOUND);
        }
        return OwnedWorkouts.toChange(sessions, command.clientId(), command.workoutId())
                .flatMap(session -> session.addExercise(new ExerciseId(command.exerciseId()))
                        .map(_ -> {
                            sessions.save(session);
                            return WorkoutView.of(session);
                        }));
    }
}
