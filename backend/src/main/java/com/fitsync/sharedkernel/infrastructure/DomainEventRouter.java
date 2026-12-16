package com.fitsync.sharedkernel.infrastructure;

import com.fitsync.sharedkernel.DomainEvent;
import com.fitsync.sharedkernel.DomainEventHandler;
import com.fitsync.sharedkernel.PublicEvent;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Delivers each domain event to every registered {@link DomainEventHandler} (observer) that observes its type.
 * <p>
 * Spring discovers all handler beans and passes them to the constructor, so registering a new observer
 * only means declaring a new handler bean. Handlers run in registration order, in the publisher's thread:
 * <ul>
 *   <li><b>internal events</b> at once, in the publisher's transaction; if a handler throws, the exception reaches the
 *   publisher and later handlers are not called (fail fast);</li>
 *   <li><b>{@link PublicEvent}s</b> after the publisher's transaction commits (never, if it rolls back), each handler
 *   in a transaction of its own; if one throws, its work is rolled back and logged, and the others still run.</li>
 * </ul>
 */
@Component
class DomainEventRouter {

    private static final Logger log = LoggerFactory.getLogger(DomainEventRouter.class);

    private final List<DomainEventHandler<?>> handlers;
    private final TransactionTemplate ownTransaction;

    DomainEventRouter(List<DomainEventHandler<?>> handlers, PlatformTransactionManager transactions) {
        this.handlers = List.copyOf(handlers);
        // REQUIRES_NEW: after a commit Spring still reports the finished transaction as active, so a handler that
        // joined it would never have its changes saved.
        this.ownTransaction = new TransactionTemplate(transactions);
        this.ownTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @EventListener
    void route(DomainEvent event) {
        if (event instanceof PublicEvent) {
            afterCommit(() -> observersOf(event).forEach(handler -> deliverAlone(handler, event)));
        } else {
            observersOf(event).forEach(handler -> deliver(handler, event));
        }
    }

    private List<DomainEventHandler<?>> observersOf(DomainEvent event) {
        return handlers.stream().filter(handler -> handler.eventType().isInstance(event)).toList();
    }

    /** Runs the delivery once the current transaction has committed, or at once when there is none. */
    private static void afterCommit(Runnable delivery) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            delivery.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                delivery.run();
            }
        });
    }

    private void deliverAlone(DomainEventHandler<?> handler, DomainEvent event) {
        try {
            ownTransaction.executeWithoutResult(status -> deliver(handler, event));
        } catch (RuntimeException failure) {
            log.error("{} failed to react to {}; the publisher's changes stay saved",
                    handler.getClass().getName(), event.getClass().getName(), failure);
        }
    }

    private static <E extends DomainEvent> void deliver(DomainEventHandler<E> handler, DomainEvent event) {
        handler.handle(handler.eventType().cast(event));
    }
}
