package com.fitsync.sharedkernel;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * An entity that is the entry point of a cluster of objects (an aggregate), e.g. a workout session with its sets.
 * <p>
 * Aggregates record domain events while their methods run, but never publish them:
 * the domain has no access to Spring or to the dispatcher. After the aggregate is saved,
 * the application layer calls {@link #pullDomainEvents()} and hands the events to the
 * {@link DomainEventDispatcher}. This keeps the domain testable with plain JUnit.
 *
 * @param <ID> the type of the identifier
 */
public abstract class AggregateRoot<ID> extends Entity<ID> {

    private final List<DomainEvent> domainEvents = new ArrayList<>();

    protected AggregateRoot(ID id) {
        super(id);
    }

    /** Records that something happened; called from the aggregate's own methods. */
    protected void registerEvent(DomainEvent event) {
        domainEvents.add(Objects.requireNonNull(event, "event must not be null"));
    }

    /** Returns the recorded events and clears them, so each event is published only once. */
    public List<DomainEvent> pullDomainEvents() {
        List<DomainEvent> events = List.copyOf(domainEvents);
        domainEvents.clear();
        return events;
    }
}
