package com.fitsync.training.infrastructure;

import com.fitsync.sharedkernel.DomainEventDispatcher;
import com.fitsync.sharedkernel.DomainEventHandler;
import com.fitsync.training.domain.WorkoutCompleted;
import org.springframework.stereotype.Component;

/**
 * Publishes the public copy of {@code WorkoutCompleted} for other modules (ADR 0004): an observer (pattern 11) of the
 * domain event that hands a {@code training.contracts.WorkoutCompleted} to the dispatcher. Other modules listen to
 * the copy, so Training's domain stays private.
 */
@Component
class PublicWorkoutCompletedPublisher implements DomainEventHandler<WorkoutCompleted> {

    private final DomainEventDispatcher events;

    PublicWorkoutCompletedPublisher(DomainEventDispatcher events) {
        this.events = events;
    }

    @Override
    public Class<WorkoutCompleted> eventType() {
        return WorkoutCompleted.class;
    }

    @Override
    public void handle(WorkoutCompleted event) {
        events.dispatch(new com.fitsync.training.contracts.WorkoutCompleted(event.sessionId().value(),
                event.clientId().value(), event.occurredOn()));
    }
}
