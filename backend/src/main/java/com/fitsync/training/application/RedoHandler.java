package com.fitsync.training.application;

import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;
import com.fitsync.training.domain.WorkoutSessionRepository;

/** Redoes the latest undone set change of the client's workout (FR-07); see {@link UndoHandler}. */
public final class RedoHandler implements CommandHandler<RedoCommand, Result<WorkoutView>> {

    private final WorkoutSessionRepository sessions;

    public RedoHandler(WorkoutSessionRepository sessions) {
        this.sessions = sessions;
    }

    @Override
    public Class<RedoCommand> commandType() {
        return RedoCommand.class;
    }

    @Override
    public Result<WorkoutView> handle(RedoCommand command) {
        return OwnedWorkouts.toChange(sessions, command.clientId(), command.workoutId())
                .flatMap(session -> session.redo()
                        .map(_ -> {
                            sessions.save(session);
                            return WorkoutView.of(session);
                        }));
    }
}
