package com.fitsync.training.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.sharedkernel.DomainEvent;
import com.fitsync.training.domain.ClientId;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.WorkoutCompleted;
import com.fitsync.training.domain.WorkoutSessionId;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** ADR 0004: the domain event is published again as its public {@code training.contracts} copy, JDK types only. */
class PublicWorkoutCompletedPublisherTest {

    @Test
    void publishesThePublicCopy() {
        List<DomainEvent> published = new ArrayList<>();
        var publisher = new PublicWorkoutCompletedPublisher(published::add);
        var session = UUID.randomUUID();
        var client = UUID.randomUUID();
        var at = Instant.parse("2026-12-22T18:30:00Z");

        publisher.handle(new WorkoutCompleted(new WorkoutSessionId(session), new ClientId(client),
                List.of(new ExerciseId(UUID.randomUUID())), at));

        assertThat(published).containsExactly(new com.fitsync.training.contracts.WorkoutCompleted(session, client, at));
        assertThat(publisher.eventType()).isEqualTo(WorkoutCompleted.class);
    }
}
