package com.fitsync.training.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-18: a session's volume is weight × reps over its working sets; warm-ups do not count. */
class WorkoutSessionVolumeTest {

    private static final Instant AT = Instant.parse("2026-12-08T18:00:00Z");

    @Test
    void addsUpTheWorkingSetsOfEveryExercise() {
        var session = WorkoutSession.builder(new ClientId(UUID.randomUUID()), AT)
                .exercise(new ExerciseId(UUID.randomUUID()))
                    .set(SetEntry.warmup(Reps.of(10), Weight.of("40")))                     // not counted
                    .set(SetEntry.working(Reps.of(5), Weight.of("80"), Rpe.of("8")))        // 400
                    .set(SetEntry.working(Reps.of(5), Weight.of("80"), Rpe.of("8.5")))      // 400
                .exercise(new ExerciseId(UUID.randomUUID()))
                    .set(SetEntry.working(Reps.of(8), Weight.of("22.5"), Rpe.of("7")))      // 180
                .build();

        assertThat(session.workingSetCount()).isEqualTo(3);
        assertThat(session.workingVolumeKg()).isEqualByComparingTo("980");
    }

    @Test
    void anEmptySessionHasNoVolume() {
        var session = WorkoutSession.builder(new ClientId(UUID.randomUUID()), AT).build();

        assertThat(session.workingSetCount()).isZero();
        assertThat(session.workingVolumeKg()).isEqualByComparingTo("0");
    }
}
