package com.fitsync.training.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.training.contracts.WorkoutSummary;
import com.fitsync.training.contracts.Workouts;
import com.fitsync.training.domain.ClientId;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.Reps;
import com.fitsync.training.domain.Rpe;
import com.fitsync.training.domain.SetEntry;
import com.fitsync.training.domain.Weight;
import com.fitsync.training.domain.WorkoutSession;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** Training's public {@code Workouts} contract against a real PostgreSQL (FR-18). */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class WorkoutsAdapterTest {

    private static final ExerciseId SQUAT = new ExerciseId(UUID.fromString("e0000000-0000-0000-0000-000000000001"));
    private static final Instant MONDAY = Instant.parse("2026-12-07T00:00:00Z");

    @Autowired
    Workouts workouts;

    @Autowired
    JpaWorkoutSessionRepository sessions;

    private final ClientId ana = new ClientId(UUID.randomUUID());

    @Test
    void listsTheClientsCompletedWorkoutsSinceADateTheLatestFirst() {
        var before = save(ana, MONDAY.minusSeconds(1), true);
        var atTheStart = save(ana, MONDAY, true);
        var later = save(ana, MONDAY.plusSeconds(86_400), true);
        save(ana, MONDAY.plusSeconds(90_000), false);                           // still in progress
        save(new ClientId(UUID.randomUUID()), MONDAY.plusSeconds(3600), true);  // another client

        var found = workouts.completedSince(ana.value(), MONDAY);

        assertThat(found).extracting(WorkoutSummary::id).containsExactly(later.id().value(), atTheStart.id().value());
        assertThat(found).extracting(WorkoutSummary::id).doesNotContain(before.id().value());
        var summary = found.getFirst();
        assertThat(summary.completedAt()).isEqualTo(MONDAY.plusSeconds(86_400));
        assertThat(summary.startedAt()).isEqualTo(MONDAY.plusSeconds(86_400 - 3600));
        assertThat(summary.exercises()).isEqualTo(1);
        assertThat(summary.workingSets()).isEqualTo(2);
        assertThat(summary.volumeKg()).isEqualByComparingTo("1000");          // 2 × 5 × 100, the warm-up left out
    }

    private WorkoutSession save(ClientId client, Instant completedAt, boolean completed) {
        var builder = WorkoutSession.builder(client, completedAt.minusSeconds(3600)).exercise(SQUAT)
                .set(SetEntry.warmup(Reps.of(5), Weight.of("60")))
                .set(SetEntry.working(Reps.of(5), Weight.of("100"), Rpe.of("8")))
                .set(SetEntry.working(Reps.of(5), Weight.of("100"), Rpe.of("8")));
        if (completed) {
            builder.completedAt(completedAt);
        }
        var session = builder.build();
        sessions.save(session);
        return session;
    }
}
