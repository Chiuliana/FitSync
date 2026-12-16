package com.fitsync.identity.infrastructure;

import com.fitsync.identity.domain.GoalChanged;
import com.fitsync.sharedkernel.DomainEventDispatcher;
import com.fitsync.sharedkernel.DomainEventHandler;
import org.springframework.stereotype.Component;

/** Publishes the public copy of {@code GoalChanged} for other modules (ADR 0004). */
@Component
class PublicGoalChangedPublisher implements DomainEventHandler<GoalChanged> {

    private final DomainEventDispatcher events;

    PublicGoalChangedPublisher(DomainEventDispatcher events) {
        this.events = events;
    }

    @Override
    public Class<GoalChanged> eventType() {
        return GoalChanged.class;
    }

    @Override
    public void handle(GoalChanged event) {
        events.dispatch(new com.fitsync.identity.contracts.GoalChanged(event.userId().value(), event.goal().name(),
                event.occurredOn()));
    }
}
