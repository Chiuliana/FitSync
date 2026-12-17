package com.fitsync.coaching.infrastructure;

import com.fitsync.coaching.application.LeaveCoachingCommand;
import com.fitsync.identity.contracts.RoleChanged;
import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.DomainEventHandler;
import org.springframework.stereotype.Component;

/**
 * Listens to Identity's public {@code RoleChanged} (an observer, pattern 11) and turns it into a Coaching command
 * (ADR 0004): somebody who got any role but coach coaches nobody.
 */
@Component
class RoleChangedListener implements DomainEventHandler<RoleChanged> {

    private static final String COACH = "COACH";

    private final CommandDispatcher commands;

    RoleChangedListener(CommandDispatcher commands) {
        this.commands = commands;
    }

    @Override
    public Class<RoleChanged> eventType() {
        return RoleChanged.class;
    }

    @Override
    public void handle(RoleChanged event) {
        if (!COACH.equals(event.role())) {
            commands.dispatch(new LeaveCoachingCommand(event.userId()));
        }
    }
}
