package com.fitsync.coaching.infrastructure;

import com.fitsync.coaching.domain.PlanAssigned;
import com.fitsync.sharedkernel.DomainEventDispatcher;
import com.fitsync.sharedkernel.DomainEventHandler;
import org.springframework.stereotype.Component;

/** Publishes the public copy of {@code PlanAssigned} for other modules (ADR 0004). */
@Component
class PublicPlanAssignedPublisher implements DomainEventHandler<PlanAssigned> {

    private final DomainEventDispatcher events;

    PublicPlanAssignedPublisher(DomainEventDispatcher events) {
        this.events = events;
    }

    @Override
    public Class<PlanAssigned> eventType() {
        return PlanAssigned.class;
    }

    @Override
    public void handle(PlanAssigned event) {
        events.dispatch(new com.fitsync.coaching.contracts.PlanAssigned(event.assignmentId().value(),
                event.coachId().value(), event.clientId().value(), event.startDate(), event.occurredOn()));
    }
}
