package com.fitsync.sharedkernel.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.fitsync.sharedkernel.DomainEventDispatcher;
import com.fitsync.sharedkernel.infrastructure.TestEvents.BodyWeightLogged;
import com.fitsync.sharedkernel.infrastructure.TestEvents.WorkoutCompleted;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * The full chain inside a small Spring context: a caller that knows only the {@link DomainEventDispatcher}
 * interface publishes an event, Spring carries it, and the {@link DomainEventRouter} delivers it to the
 * observer beans that Spring discovered on its own.
 */
@SpringJUnitConfig(classes = {
        SpringDomainEventDispatcher.class,
        DomainEventRouter.class,
        DomainEventDispatcherIntegrationTest.Observers.class})
class DomainEventDispatcherIntegrationTest {

    @Configuration
    static class Observers {
        @Bean
        PlatformTransactionManager transactions() {
            return mock(PlatformTransactionManager.class);              // no public events here, so it is never used
        }

        @Bean
        RecordingHandler<WorkoutCompleted> workoutObserver() {
            return new RecordingHandler<>(WorkoutCompleted.class);
        }

        @Bean
        RecordingHandler<BodyWeightLogged> weightObserver() {
            return new RecordingHandler<>(BodyWeightLogged.class);
        }
    }

    @Autowired
    DomainEventDispatcher dispatcher;

    @Autowired
    RecordingHandler<WorkoutCompleted> workoutObserver;

    @Autowired
    RecordingHandler<BodyWeightLogged> weightObserver;

    @Test
    void anEventPublishedThroughTheInterfaceReachesOnlyItsObservers() {
        var event = new WorkoutCompleted("s-1");

        dispatcher.dispatch(event);

        assertThat(workoutObserver.received).containsExactly(event);
        assertThat(weightObserver.received).isEmpty();
    }
}
