package com.fitsync.sharedkernel.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

import com.fitsync.sharedkernel.DomainEvent;
import com.fitsync.sharedkernel.infrastructure.TestEvents.BodyWeightLogged;
import com.fitsync.sharedkernel.infrastructure.TestEvents.WorkoutCompleted;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Demonstrates the Observer pattern (pattern 11): one event, many independent observers,
 * and a publisher that knows none of them. Plain Java, no Spring.
 */
class DomainEventRouterTest {

    @Test
    void deliversAnEventToEveryObserverOfItsType() {
        // e.g. Notification and Social both react to a completed workout
        var notification = new RecordingHandler<>(WorkoutCompleted.class);
        var social = new RecordingHandler<>(WorkoutCompleted.class);
        var router = new DomainEventRouter(List.of(notification, social));

        var event = new WorkoutCompleted("s-1");
        router.route(event);

        assertThat(notification.received).containsExactly(event);
        assertThat(social.received).containsExactly(event);
    }

    @Test
    void doesNotDeliverAnEventToObserversOfOtherTypes() {
        var weightObserver = new RecordingHandler<>(BodyWeightLogged.class);
        var router = new DomainEventRouter(List.of(weightObserver));

        router.route(new WorkoutCompleted("s-1"));

        assertThat(weightObserver.received).isEmpty();
    }

    @Test
    void anEventWithNoObserversIsSimplyIgnored() {
        var router = new DomainEventRouter(List.of());

        assertThatNoException().isThrownBy(() -> router.route(new WorkoutCompleted("s-1")));
    }

    @Test
    void anObserverOfASupertypeReceivesAllItsSubtypes() {
        // e.g. an audit log that records every domain event
        var auditLog = new RecordingHandler<>(DomainEvent.class);
        var router = new DomainEventRouter(List.of(auditLog));

        router.route(new WorkoutCompleted("s-1"));
        router.route(new BodyWeightLogged(82.5));

        assertThat(auditLog.received).hasSize(2);
    }
}
