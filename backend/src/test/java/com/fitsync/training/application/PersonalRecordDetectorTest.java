package com.fitsync.training.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.training.application.TrainingFakes.InMemoryPersonalRecordRepository;
import com.fitsync.training.application.TrainingFakes.InMemoryWorkoutSessionRepository;
import com.fitsync.training.application.TrainingFakes.RecordingEventDispatcher;
import com.fitsync.training.domain.ClientId;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.PersonalRecordAchieved;
import com.fitsync.training.domain.PersonalRecordId;
import com.fitsync.training.domain.RecordKind;
import com.fitsync.training.domain.RecordValue;
import com.fitsync.training.domain.Reps;
import com.fitsync.training.domain.Rpe;
import com.fitsync.training.domain.Weight;
import com.fitsync.training.domain.WorkoutCompleted;
import com.fitsync.training.domain.WorkoutSession;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Observer pattern (pattern 11), FR-08: the detector observes {@link WorkoutCompleted} and keeps the maximum-weight
 * records. The event is handed to it directly, as the dispatcher would.
 */
class PersonalRecordDetectorTest {

    private static final ClientId ANA = new ClientId(UUID.randomUUID());
    private static final ExerciseId SQUAT = new ExerciseId(UUID.randomUUID());
    private static final ExerciseId BENCH = new ExerciseId(UUID.randomUUID());
    private static final Instant MONDAY = Instant.parse("2026-11-30T18:00:00Z");
    private static final Instant THURSDAY = MONDAY.plusSeconds(3 * 24 * 3600);

    private final InMemoryWorkoutSessionRepository sessions = new InMemoryWorkoutSessionRepository();
    private final InMemoryPersonalRecordRepository records = new InMemoryPersonalRecordRepository();
    private final RecordingEventDispatcher events = new RecordingEventDispatcher();
    private final PersonalRecordDetector detector = new PersonalRecordDetector(sessions, records, events);

    @Test
    void observesWorkoutCompleted() {
        assertThat(detector.eventType()).isEqualTo(WorkoutCompleted.class);
    }

    @Test
    void theFirstWorkoutSetsTheRecordsQuietly() {
        detector.handle(complete(MONDAY, "100", "70"));

        assertThat(records.findById(maxWeight(SQUAT))).hasValueSatisfying(
                record -> assertThat(record.value()).isEqualTo(RecordValue.of("100")));
        assertThat(records.findById(maxWeight(BENCH))).hasValueSatisfying(
                record -> assertThat(record.value()).isEqualTo(RecordValue.of("70")));
        assertThat(events.published).isEmpty();
    }

    @Test
    void aHeavierWorkingSetBeatsTheRecordAndIsPublished() {
        detector.handle(complete(MONDAY, "100", "70"));

        var thursday = complete(THURSDAY, "102.5", "70");   // squat heavier, bench the same
        detector.handle(thursday);

        assertThat(records.findById(maxWeight(SQUAT)).orElseThrow().value()).isEqualTo(RecordValue.of("102.5"));
        assertThat(records.findById(maxWeight(BENCH)).orElseThrow().value()).isEqualTo(RecordValue.of("70"));
        assertThat(events.published).filteredOn(event -> ((PersonalRecordAchieved) event).kind() == RecordKind.MAX_WEIGHT)
                .containsExactly(new PersonalRecordAchieved(ANA, SQUAT, RecordKind.MAX_WEIGHT,
                RecordValue.of("100"), RecordValue.of("102.5"), thursday.sessionId(), THURSDAY.plusSeconds(3600)));
    }

    @Test
    void warmupsNeverCountAsRecords() {
        detector.handle(complete(MONDAY, "100", "70"));
        var withHeavyWarmup = WorkoutSession.builder(ANA, THURSDAY)
                .exercise(SQUAT).warmupSet(Reps.of(1), Weight.of("140")).workingSet(Reps.of(5), Weight.of("100"),
                        Rpe.of("8"))
                .build();

        detector.handle(saveCompleted(withHeavyWarmup));

        assertThat(records.findById(maxWeight(SQUAT)).orElseThrow().value()).isEqualTo(RecordValue.of("100"));
        assertThat(events.published).isEmpty();
    }

    @Test
    void eachClientHasTheirOwnRecords() {
        detector.handle(complete(MONDAY, "100", "70"));
        var bob = new ClientId(UUID.randomUUID());
        var bobsWorkout = WorkoutSession.builder(bob, THURSDAY)
                .exercise(SQUAT).workingSet(Reps.of(5), Weight.of("60"), Rpe.of("8")).build();

        detector.handle(saveCompleted(bobsWorkout));

        assertThat(records.findById(new PersonalRecordId(bob, SQUAT, RecordKind.MAX_WEIGHT)).orElseThrow().value())
                .isEqualTo(RecordValue.of("60"));
        assertThat(records.findById(maxWeight(SQUAT)).orElseThrow().value()).isEqualTo(RecordValue.of("100"));
        assertThat(events.published).isEmpty();
    }

    // --- helpers

    private WorkoutCompleted complete(Instant started, String squatKg, String benchKg) {
        return saveCompleted(WorkoutSession.builder(ANA, started)
                .exercise(SQUAT).warmupSet(Reps.of(10), Weight.of("60"))
                    .workingSet(Reps.of(5), Weight.of(squatKg), Rpe.of("8"))
                .exercise(BENCH).workingSet(Reps.of(8), Weight.of(benchKg), Rpe.of("8"))
                .build());
    }

    /** Completes the session and saves it, as {@code CompleteWorkoutHandler} does before the event is published. */
    private WorkoutCompleted saveCompleted(WorkoutSession session) {
        var event = session.complete(session.startedAt().plusSeconds(3600)).orElseThrow();
        sessions.save(session);
        return event;
    }

    private static PersonalRecordId maxWeight(ExerciseId exercise) {
        return new PersonalRecordId(ANA, exercise, RecordKind.MAX_WEIGHT);
    }
    @Test
    void moreRepsAtTheSameWeightBeatTheEstimatedOneRepMaxAndTheVolumeButNotTheMaximumWeight() {
        detector.handle(complete(MONDAY, "100", "70"));                 // squat 100 × 5, bench 70 × 8
        var thursday = saveCompleted(WorkoutSession.builder(ANA, THURSDAY)
                .exercise(SQUAT).workingSet(Reps.of(8), Weight.of("100"), Rpe.of("9")).build());

        detector.handle(thursday);

        assertThat(records.findById(maxWeight(SQUAT)).orElseThrow().value()).isEqualTo(RecordValue.of("100"));
        assertThat(records.findById(new PersonalRecordId(ANA, SQUAT, RecordKind.ESTIMATED_1RM)).orElseThrow().value())
                .isEqualTo(RecordValue.of("126.7"));                    // Epley: 100 × (1 + 8/30)
        assertThat(records.findById(new PersonalRecordId(ANA, SQUAT, RecordKind.VOLUME)).orElseThrow().value())
                .isEqualTo(RecordValue.of("800"));
        assertThat(events.published).extracting(event -> ((PersonalRecordAchieved) event).kind())
                .containsExactly(RecordKind.ESTIMATED_1RM, RecordKind.VOLUME);
    }
}
