package com.fitsync.sharedkernel.infrastructure;

import com.fitsync.sharedkernel.DomainEvent;
import com.fitsync.sharedkernel.DomainEventHandler;
import java.util.List;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Delivers each domain event to every registered {@link DomainEventHandler} (observer) that observes its type.
 * <p>
 * Spring discovers all handler beans and passes them to the constructor, so registering a new observer
 * only means declaring a new handler bean. The routing itself is plain Java and is unit tested
 * without Spring. Handlers run synchronously, in registration order; if one throws, the exception
 * reaches the publisher and later handlers are not called (fail fast).
 */
@Component
class DomainEventRouter {

    private final List<DomainEventHandler<?>> handlers;

    DomainEventRouter(List<DomainEventHandler<?>> handlers) {
        this.handlers = List.copyOf(handlers);
    }

    @EventListener
    void route(DomainEvent event) {
        for (DomainEventHandler<?> handler : handlers) {
            if (handler.eventType().isInstance(event)) {
                deliver(handler, event);
            }
        }
    }

    private static <E extends DomainEvent> void deliver(DomainEventHandler<E> handler, DomainEvent event) {
        handler.handle(handler.eventType().cast(event));
    }
}
