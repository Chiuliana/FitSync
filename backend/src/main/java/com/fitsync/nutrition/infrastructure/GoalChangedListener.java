package com.fitsync.nutrition.infrastructure;

import com.fitsync.identity.contracts.GoalChanged;
import com.fitsync.nutrition.application.RecalculateDailyTargetCommand;
import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.DomainEventHandler;
import org.springframework.stereotype.Component;

/**
 * Listens to Identity's public {@code GoalChanged} (an observer, pattern 11) and turns it into a Nutrition command
 * (ADR 0004), so the stored target follows the goal, as Training's progression strategies already do (pattern 4).
 */
@Component
class GoalChangedListener implements DomainEventHandler<GoalChanged> {

    private final CommandDispatcher commands;

    GoalChangedListener(CommandDispatcher commands) {
        this.commands = commands;
    }

    @Override
    public Class<GoalChanged> eventType() {
        return GoalChanged.class;
    }

    @Override
    public void handle(GoalChanged event) {
        commands.dispatch(new RecalculateDailyTargetCommand(event.userId()));
    }
}
