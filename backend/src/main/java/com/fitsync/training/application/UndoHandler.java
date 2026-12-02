package com.fitsync.training.application;

import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;
import com.fitsync.training.domain.WorkoutSessionRepository;

/**
 * Undoes the latest set change of the client's workout (FR-07). The session's {@code CommandHistory} (the invoker of
 * pattern 13) was loaded with the session, so it remembers the changes made in earlier requests.
 */
public final class UndoHandler implements CommandHandler<UndoCommand, Result<WorkoutView>> {

    private final WorkoutSessionRepository sessions;

    public UndoHandler(WorkoutSessionRepository sessions) {
        this.sessions = sessions;
    }

    @Override
    public Class<UndoCommand> commandType() {
        return UndoCommand.class;
    }

    @Override
    public Result<WorkoutView> handle(UndoCommand command) {
        return OwnedWorkouts.toChange(sessions, command.clientId(), command.workoutId())
                .flatMap(session -> session.undo()
                        .map(_ -> {
                            sessions.save(session);
                            return WorkoutView.of(session);
                        }));
    }
}
