package com.fitsync.training.application;

import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;
import com.fitsync.training.domain.ClientId;
import com.fitsync.training.domain.TrainingErrors;
import com.fitsync.training.domain.WorkoutSession;
import com.fitsync.training.domain.WorkoutSessionRepository;
import java.time.Clock;

/** Starts a workout now, empty, for the client in the token (FR-05). */
public final class StartWorkoutHandler implements CommandHandler<StartWorkoutCommand, Result<WorkoutView>> {

    private final WorkoutSessionRepository sessions;
    private final Clock clock;

    public StartWorkoutHandler(WorkoutSessionRepository sessions, Clock clock) {
        this.sessions = sessions;
        this.clock = clock;
    }

    @Override
    public Class<StartWorkoutCommand> commandType() {
        return StartWorkoutCommand.class;
    }

    @Override
    public Result<WorkoutView> handle(StartWorkoutCommand command) {
        if (command.notes() != null && command.notes().strip().length() > WorkoutSession.MAX_NOTES_LENGTH) {
            return Result.failure(TrainingErrors.WORKOUT_NOTES_TOO_LONG);
        }
        var session = WorkoutSession.builder(new ClientId(command.clientId()), clock.instant())
                .notes(command.notes())
                .build();
        sessions.save(session);
        return Result.success(WorkoutView.of(session));
    }
}
