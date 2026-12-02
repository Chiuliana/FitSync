package com.fitsync.training.application;

import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.DomainEventDispatcher;
import com.fitsync.sharedkernel.Result;
import com.fitsync.training.domain.WorkoutSessionRepository;
import java.time.Clock;

/**
 * Completes a workout now (FR-05) and publishes what the session recorded: a {@code WorkoutCompleted} event
 * (Observer, pattern 11), the start of the progression flow (specification, section 7).
 * <p>
 * The order matters: the session is saved first, then its events are published. The dispatcher runs inside the same
 * transaction (the command's), so if an observer fails, the completion is rolled back too and nothing is half done.
 */
public final class CompleteWorkoutHandler implements CommandHandler<CompleteWorkoutCommand, Result<WorkoutView>> {

    private final WorkoutSessionRepository sessions;
    private final DomainEventDispatcher events;
    private final Clock clock;

    public CompleteWorkoutHandler(WorkoutSessionRepository sessions, DomainEventDispatcher events, Clock clock) {
        this.sessions = sessions;
        this.events = events;
        this.clock = clock;
    }

    @Override
    public Class<CompleteWorkoutCommand> commandType() {
        return CompleteWorkoutCommand.class;
    }

    @Override
    public Result<WorkoutView> handle(CompleteWorkoutCommand command) {
        return OwnedWorkouts.toChange(sessions, command.clientId(), command.workoutId())
                .flatMap(session -> session.complete(clock.instant())
                        .map(_ -> {
                            sessions.save(session);
                            events.dispatchAll(session.pullDomainEvents());
                            return WorkoutView.of(session);
                        }));
    }
}
