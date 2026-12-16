package com.fitsync.sharedkernel.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNoException;

import com.fitsync.sharedkernel.DomainEvent;
import com.fitsync.sharedkernel.infrastructure.TestEvents.BodyWeightLogged;
import com.fitsync.sharedkernel.infrastructure.TestEvents.PlanAssigned;
import com.fitsync.sharedkernel.infrastructure.TestEvents.WorkoutCompleted;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Demonstrates the Observer pattern (pattern 11): one event, many independent observers,
 * and a publisher that knows none of them. No Spring context, only
 * a fake transaction manager, because public events wait for the commit.
 */
class DomainEventRouterTest {

    private final FakeTransactionManager transactions = new FakeTransactionManager();
    private final TransactionTemplate publisher = new TransactionTemplate(transactions);

    @Test
    void deliversAnEventToEveryObserverOfItsType() {
        // e.g. Notification and Social both react to a completed workout
        var notification = new RecordingHandler<>(WorkoutCompleted.class);
        var social = new RecordingHandler<>(WorkoutCompleted.class);
        var router = new DomainEventRouter(List.of(notification, social), transactions);

        var event = new WorkoutCompleted("s-1");
        router.route(event);

        assertThat(notification.received).containsExactly(event);
        assertThat(social.received).containsExactly(event);
    }

    @Test
    void doesNotDeliverAnEventToObserversOfOtherTypes() {
        var weightObserver = new RecordingHandler<>(BodyWeightLogged.class);
        var router = new DomainEventRouter(List.of(weightObserver), transactions);

        router.route(new WorkoutCompleted("s-1"));

        assertThat(weightObserver.received).isEmpty();
    }

    @Test
    void anEventWithNoObserversIsSimplyIgnored() {
        var router = new DomainEventRouter(List.of(), transactions);

        assertThatNoException().isThrownBy(() -> router.route(new WorkoutCompleted("s-1")));
    }

    @Test
    void anObserverOfASupertypeReceivesAllItsSubtypes() {
        // e.g. an audit log that records every domain event
        var auditLog = new RecordingHandler<>(DomainEvent.class);
        var router = new DomainEventRouter(List.of(auditLog), transactions);

        router.route(new WorkoutCompleted("s-1"));
        router.route(new BodyWeightLogged(82.5));

        assertThat(auditLog.received).hasSize(2);
    }

    @Test
    void anInternalEventIsDeliveredInsideThePublishersTransactionAndItsFailureReachesThePublisher() {
        var observer = new RecordingHandler<>(WorkoutCompleted.class);
        var router = new DomainEventRouter(List.of(observer, new FailingHandler<>(WorkoutCompleted.class)), transactions);

        assertThatIllegalStateException().isThrownBy(() -> publisher.executeWithoutResult(status -> {
            try {
                router.route(new WorkoutCompleted("s-1"));
            } finally {
                assertThat(observer.received).hasSize(1);
            }
        }));
        assertThat(transactions.commits).isZero();
    }

    @Test
    void aPublicEventWaitsForTheCommit() {
        var observer = new RecordingHandler<>(PlanAssigned.class);
        var router = new DomainEventRouter(List.of(observer), transactions);

        publisher.executeWithoutResult(status -> {
            router.route(new PlanAssigned("p-1"));
            assertThat(observer.received).isEmpty();
        });

        assertThat(observer.received).hasSize(1);
        assertThat(transactions.commits).isEqualTo(2);              // the publisher's and the observer's own
    }

    @Test
    void aPublicEventIsForgottenWhenThePublisherRollsBack() {
        var observer = new RecordingHandler<>(PlanAssigned.class);
        var router = new DomainEventRouter(List.of(observer), transactions);

        publisher.executeWithoutResult(status -> {
            router.route(new PlanAssigned("p-1"));
            status.setRollbackOnly();
        });

        assertThat(observer.received).isEmpty();
    }

    @Test
    void anObserverOfAPublicEventThatFailsStopsNeitherThePublisherNorTheOthers() {
        var observer = new RecordingHandler<>(PlanAssigned.class);
        var router = new DomainEventRouter(List.of(new FailingHandler<>(PlanAssigned.class), observer), transactions);

        assertThatNoException().isThrownBy(() ->
                publisher.executeWithoutResult(status -> router.route(new PlanAssigned("p-1"))));

        assertThat(observer.received).hasSize(1);
        assertThat(transactions.rollbacks).isEqualTo(1);            // only the failing observer's
    }

    private static final class FailingHandler<E extends DomainEvent> extends RecordingHandler<E> {
        FailingHandler(Class<E> eventType) {
            super(eventType);
        }

        @Override
        public void handle(E event) {
            throw new IllegalStateException("broken observer");
        }
    }

    /** Spring's real transaction life cycle (synchronizations included) without a database. */
    private static final class FakeTransactionManager extends AbstractPlatformTransactionManager {
        int commits;
        int rollbacks;

        @Override
        protected Object doGetTransaction() {
            return new Object();
        }

        @Override
        protected void doBegin(Object transaction, TransactionDefinition definition) {
        }

        @Override
        protected void doCommit(DefaultTransactionStatus status) {
            commits++;
        }

        @Override
        protected void doRollback(DefaultTransactionStatus status) {
            rollbacks++;
        }
    }
}
