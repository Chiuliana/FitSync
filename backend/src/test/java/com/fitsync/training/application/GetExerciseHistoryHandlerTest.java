package com.fitsync.training.application;

import com.fitsync.training.domain.RecordValue;
import com.fitsync.training.domain.RecordKind;
import com.fitsync.training.domain.PersonalRecordId;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.sharedkernel.Result;
import com.fitsync.training.application.TrainingFakes.InMemoryExerciseRepository;
import com.fitsync.training.application.TrainingFakes.InMemoryPersonalRecordRepository;
import com.fitsync.training.application.TrainingFakes.InMemoryWorkoutSessionRepository;
import com.fitsync.training.domain.ClientId;
import com.fitsync.training.domain.Equipment;
import com.fitsync.training.domain.Exercise;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.ExerciseType;
import com.fitsync.training.domain.MuscleGroup;
import com.fitsync.training.domain.PersonalRecord;
import com.fitsync.training.domain.Reps;
import com.fitsync.training.domain.Rpe;
import com.fitsync.training.domain.TrainingErrors;
import com.fitsync.training.domain.Weight;
import com.fitsync.training.domain.WorkoutSession;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-08: the client's history and record on one exercise; only completed workouts, only their own. */
class GetExerciseHistoryHandlerTest {

    private static final Exercise SQUAT = Exercise.of(new ExerciseId(UUID.randomUUID()), "Back Squat",
            MuscleGroup.QUADRICEPS, Equipment.BARBELL, ExerciseType.COMPOUND, Weight.of("2.5"));
    private static final Instant MONDAY = Instant.parse("2026-11-30T18:00:00Z");

    private final InMemoryWorkoutSessionRepository sessions = new InMemoryWorkoutSessionRepository();
    private final InMemoryPersonalRecordRepository records = new InMemoryPersonalRecordRepository();
    private final GetExerciseHistoryHandler handler =
            new GetExerciseHistoryHandler(sessions, records, new InMemoryExerciseRepository(SQUAT));
    private final UUID ana = UUID.randomUUID();

    @Test
    void anExerciseNeverDoneHasAnEmptyHistoryAndNoRecord() {
        var history = handler.handle(new GetExerciseHistoryQuery(ana, SQUAT.id().value())).orElseThrow();

        assertThat(history.exerciseId()).isEqualTo(SQUAT.id().value());
        assertThat(history.workouts()).isEmpty();
        assertThat(history.maxWeight()).isNull();
    }

    @Test
    void showsTheCompletedWorkoutsNewestFirstWithTheRecord() {
        var monday = completed(ana, MONDAY, "100");
        var thursday = completed(ana, MONDAY.plusSeconds(3 * 24 * 3600), "102.5");
        sessions.save(WorkoutSession.builder(new ClientId(ana), MONDAY.plusSeconds(6 * 24 * 3600))   // in progress
                .exercise(SQUAT.id()).workingSet(Reps.of(5), Weight.of("105"), Rpe.of("9")).build());
        completed(UUID.randomUUID(), MONDAY, "140");                                                   // someone else
        records.save(PersonalRecord.first(new PersonalRecordId(new ClientId(ana), SQUAT.id(), RecordKind.MAX_WEIGHT), RecordValue.of("102.5"), thursday.id(),
                thursday.completedAt().orElseThrow()));

        var history = handler.handle(new GetExerciseHistoryQuery(ana, SQUAT.id().value())).orElseThrow();

        assertThat(history.workouts()).extracting(ExerciseHistoryView.PerformanceView::workoutId)
                .containsExactly(thursday.id().value(), monday.id().value());
        assertThat(history.workouts().getFirst().sets()).singleElement()
                .satisfies(set -> assertThat(set.weightKg()).isEqualByComparingTo("102.5"));
        assertThat(history.maxWeight().weightKg()).isEqualByComparingTo("102.5");
        assertThat(history.maxWeight().workoutId()).isEqualTo(thursday.id().value());
    }

    @Test
    void anUnknownExerciseIsNotFound() {
        assertThat(handler.handle(new GetExerciseHistoryQuery(ana, UUID.randomUUID())))
                .isEqualTo(Result.failure(TrainingErrors.EXERCISE_NOT_FOUND));
    }

    private WorkoutSession completed(UUID client, Instant started, String kg) {
        var session = WorkoutSession.builder(new ClientId(client), started)
                .completedAt(started.plusSeconds(3600))
                .exercise(SQUAT.id()).workingSet(Reps.of(5), Weight.of(kg), Rpe.of("8"))
                .build();
        sessions.save(session);
        return session;
    }
}
