package com.fitsync.sharedkernel;

import java.util.Collection;

/**
 * Subject (GoF Observer): delivers domain events to every {@link DomainEventHandler} that observes them.
 * <p>
 * Modules depend only on this interface; the implementation lives in {@code sharedkernel.infrastructure}.
 * An event may have zero, one or many handlers.
 */
public interface DomainEventDispatcher {

    void dispatch(DomainEvent event);

    default void dispatchAll(Collection<? extends DomainEvent> events) {
        events.forEach(this::dispatch);
    }
}
