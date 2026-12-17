package com.fitsync.identity.infrastructure;

import com.fitsync.identity.domain.RoleChanged;
import com.fitsync.sharedkernel.DomainEventDispatcher;
import com.fitsync.sharedkernel.DomainEventHandler;
import org.springframework.stereotype.Component;

/** Publishes the public copy of {@code RoleChanged} for other modules (ADR 0004). */
@Component
class PublicRoleChangedPublisher implements DomainEventHandler<RoleChanged> {

    private final DomainEventDispatcher events;

    PublicRoleChangedPublisher(DomainEventDispatcher events) {
        this.events = events;
    }

    @Override
    public Class<RoleChanged> eventType() {
        return RoleChanged.class;
    }

    @Override
    public void handle(RoleChanged event) {
        events.dispatch(new com.fitsync.identity.contracts.RoleChanged(event.userId().value(), event.role().name(),
                event.occurredOn()));
    }
}
