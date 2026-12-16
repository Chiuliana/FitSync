package com.fitsync.social.infrastructure;

import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.DomainEventHandler;
import com.fitsync.social.application.RecordChallengeWorkoutCommand;
import com.fitsync.training.contracts.WorkoutCompleted;
import org.springframework.stereotype.Component;

/**
 * Listens to Training's public {@code WorkoutCompleted} (an observer, pattern 11) and turns it into a Social command
 * (ADR 0004), so challenge workouts are counted without Training knowing that Social exists. It runs
 * after the completion is saved, in its own transaction.
 */
@Component
class ChallengeWorkoutListener implements DomainEventHandler<WorkoutCompleted> {

    private final CommandDispatcher commands;

    ChallengeWorkoutListener(CommandDispatcher commands) {
        this.commands = commands;
    }

    @Override
    public Class<WorkoutCompleted> eventType() {
        return WorkoutCompleted.class;
    }

    @Override
    public void handle(WorkoutCompleted event) {
        commands.dispatch(new RecordChallengeWorkoutCommand(event.clientId(), event.occurredOn()));
    }
}
