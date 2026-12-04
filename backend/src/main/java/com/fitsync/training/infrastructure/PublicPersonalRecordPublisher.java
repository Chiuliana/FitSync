package com.fitsync.training.infrastructure;

import com.fitsync.sharedkernel.DomainEventDispatcher;
import com.fitsync.sharedkernel.DomainEventHandler;
import com.fitsync.training.domain.PersonalRecordAchieved;
import org.springframework.stereotype.Component;

/** Publishes the public copy of {@code PersonalRecordAchieved} for other modules (ADR 0004). */
@Component
class PublicPersonalRecordPublisher implements DomainEventHandler<PersonalRecordAchieved> {

    private final DomainEventDispatcher events;

    PublicPersonalRecordPublisher(DomainEventDispatcher events) {
        this.events = events;
    }

    @Override
    public Class<PersonalRecordAchieved> eventType() {
        return PersonalRecordAchieved.class;
    }

    @Override
    public void handle(PersonalRecordAchieved event) {
        events.dispatch(new com.fitsync.training.contracts.PersonalRecordAchieved(event.clientId().value(),
                event.exerciseId().value(), event.kind().name(), event.previous().kg(), event.achieved().kg(),
                event.occurredOn()));
    }
}
