package com.fitsync.training.application;

import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;
import com.fitsync.training.domain.SetEntryId;
import com.fitsync.training.domain.WorkoutSessionRepository;

/** Removes a set from the client's workout through a {@code RemoveSetLogCommand} (FR-07, pattern 13). */
public final class RemoveSetHandler implements CommandHandler<RemoveSetCommand, Result<WorkoutView>> {

    private final WorkoutSessionRepository sessions;

    public RemoveSetHandler(WorkoutSessionRepository sessions) {
        this.sessions = sessions;
    }

    @Override
    public Class<RemoveSetCommand> commandType() {
        return RemoveSetCommand.class;
    }

    @Override
    public Result<WorkoutView> handle(RemoveSetCommand command) {
        return OwnedWorkouts.toChange(sessions, command.clientId(), command.workoutId())
                .flatMap(session -> session.removeSet(new SetEntryId(command.setId()))
                        .map(_ -> {
                            sessions.save(session);
                            return WorkoutView.of(session);
                        }));
    }
}
