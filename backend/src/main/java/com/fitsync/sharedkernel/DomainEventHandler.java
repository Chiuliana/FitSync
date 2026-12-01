package com.fitsync.sharedkernel;

/**
 * Observer (GoF): reacts to one type of domain event.
 * <p>
 * A module that wants to react to an event (e.g. Notification reacting to {@code ProgressionSuggested})
 * implements this interface; the {@link DomainEventDispatcher} delivers matching events to it.
 * The publisher never knows which handlers exist, so new reactions are added without changing it.
 *
 * @param <E> the type of event this handler observes
 */
public interface DomainEventHandler<E extends DomainEvent> {

    /** The event type this handler observes; subtypes of it are delivered too. */
    Class<E> eventType();

    void handle(E event);
}
