package com.fitsync.training.infrastructure;

import com.fitsync.sharedkernel.DomainEventDispatcher;
import com.fitsync.sharedkernel.DomainEventHandler;
import com.fitsync.training.domain.ProgressionSuggested;
import org.springframework.stereotype.Component;

/** Publishes the public copy of {@code ProgressionSuggested} for other modules (ADR 0004). */
@Component
class PublicProgressionSuggestedPublisher implements DomainEventHandler<ProgressionSuggested> {

    private final DomainEventDispatcher events;

    PublicProgressionSuggestedPublisher(DomainEventDispatcher events) {
        this.events = events;
    }

    @Override
    public Class<ProgressionSuggested> eventType() {
        return ProgressionSuggested.class;
    }

    @Override
    public void handle(ProgressionSuggested event) {
        var target = event.target();
        events.dispatch(new com.fitsync.training.contracts.ProgressionSuggested(event.suggestionId().value(),
                event.clientId().value(), event.exerciseId().value(), target.weight().kg(), target.reps().value(),
                target.reason().name(), event.occurredOn()));
    }
}
