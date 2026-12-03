package com.fitsync.training.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.training.application.TrainingFakes.InMemoryExerciseRepository;
import com.fitsync.training.application.TrainingFakes.InMemoryProgressionSuggestionRepository;
import com.fitsync.training.application.TrainingFakes.InMemoryWorkoutSessionRepository;
import com.fitsync.training.application.TrainingFakes.RecordingEventDispatcher;
import com.fitsync.training.domain.ClientId;
import com.fitsync.training.domain.Equipment;
import com.fitsync.training.domain.Exercise;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.ExerciseType;
import com.fitsync.training.domain.Goal;
import com.fitsync.training.domain.MuscleGroup;
import com.fitsync.training.domain.NextTarget;
import com.fitsync.training.domain.ProgressionEngine;
import com.fitsync.training.domain.ProgressionReason;
import com.fitsync.training.domain.ProgressionSuggested;
import com.fitsync.training.domain.Reps;
import com.fitsync.training.domain.Rpe;
import com.fitsync.training.domain.SuggestionStatus;
import com.fitsync.training.domain.Weight;
import com.fitsync.training.domain.WorkoutCompleted;
import com.fitsync.training.domain.WorkoutSession;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Observer pattern (pattern 11), FR-09: the handler observes {@link WorkoutCompleted}, runs the engine for every
 * trained exercise and keeps one PROPOSED suggestion per exercise. The event is handed to it directly, as the
 * dispatcher would.
 */
class ProgressionSuggestionHandlerTest {

    private static final ClientId ANA = new ClientId(UUID.randomUUID());
    private static final Exercise BENCH = Exercise.of(new ExerciseId(UUID.randomUUID()), "Barbell Bench Press",
            MuscleGroup.CHEST, Equipment.BARBELL, ExerciseType.COMPOUND, Weight.of("2.5"));
    private static final Exercise CABLE_FLY = Exercise.of(new ExerciseId(UUID.randomUUID()), "Cable Fly",
            MuscleGroup.CHEST, Equipment.CABLE, ExerciseType.ISOLATION, Weight.of("2.5"));
    private static final Instant MONDAY = Instant.parse("2026-11-30T18:00:00Z");
    private static final long DAYS_3 = 3 * 24 * 3600;

    private final InMemoryWorkoutSessionRepository sessions = new InMemoryWorkoutSessionRepository();
    private final InMemoryProgressionSuggestionRepository suggestions = new InMemoryProgressionSuggestionRepository();
    private final RecordingEventDispatcher events = new RecordingEventDispatcher();
    /** Every client bulks unless a test says otherwise: the specification's table (compound linear, isolation double). */
    private final Map<ClientId, Goal> goals = new HashMap<>();
    private final ProgressionSuggestionHandler handler = new ProgressionSuggestionHandler(sessions,
            new InMemoryExerciseRepository(BENCH, CABLE_FLY), suggestions, ProgressionEngine.standard(),
            client -> goals.getOrDefault(client, Goal.BULK), events);

    @Test
    void observesWorkoutCompleted() {
        assertThat(handler.eventType()).isEqualTo(WorkoutCompleted.class);
    }

    @Test
    void theFirstWorkoutGetsASuggestionForEveryTrainedExercise() {
        var completed = complete(ANA, MONDAY, "100", 5);

        handler.handle(completed);

        // One workout is not "two in a row", so the engine holds: same weight, same 5 reps (linear: the range is 5).
        var bench = suggestions.findLatest(ANA, BENCH.id()).orElseThrow();
        assertThat(bench.target()).isEqualTo(target("100", 5, ProgressionReason.HOLD));
        assertThat(bench.status()).isEqualTo(SuggestionStatus.PROPOSED);
        assertThat(bench.basedOn()).isEqualTo(completed.sessionId());
        // The cable fly is an isolation exercise: double progression, 8 reps done → aim for 9.
        var fly = suggestions.findLatest(ANA, CABLE_FLY.id()).orElseThrow();
        assertThat(fly.target()).isEqualTo(target("20", 9, ProgressionReason.HOLD));

        assertThat(events.published).hasSize(2).allSatisfy(event ->
                assertThat(event).isInstanceOf(ProgressionSuggested.class));
    }

    @Test
    void theClientsGoalChoosesTheStrategiesOfTheWholeWorkout() {
        goals.put(ANA, Goal.MAINTAIN);

        handler.handle(complete(ANA, MONDAY, "100", 5));

        // Maintain (pattern 4): double progression for every lift. The bench's 5 reps are below 8: keep 100 kg, aim
        // for 8. Under a bulk the same workout gave "hold at 5" (linear), see the first test.
        assertThat(suggestions.findLatest(ANA, BENCH.id()).orElseThrow().target())
                .isEqualTo(target("100", 8, ProgressionReason.TOO_HARD));
        assertThat(suggestions.findLatest(ANA, CABLE_FLY.id()).orElseThrow().target())
                .isEqualTo(target("20", 9, ProgressionReason.HOLD));
    }

    @Test
    void aNewSuggestionSupersedesThePreviousOne() {
        handler.handle(complete(ANA, MONDAY, "100", 5));

        handler.handle(complete(ANA, MONDAY.plusSeconds(DAYS_3), "100", 5));

        // Two workouts in a row with every set on target at RPE 8: linear progression adds 2.5 kg.
        var all = suggestions.all(ANA, BENCH.id());
        assertThat(all).hasSize(2);
        assertThat(all.get(0).status()).isEqualTo(SuggestionStatus.SUPERSEDED);
        assertThat(all.get(1).status()).isEqualTo(SuggestionStatus.PROPOSED);
        assertThat(all.get(1).target()).isEqualTo(target("102.5", 5, ProgressionReason.INCREASE));
    }

    @Test
    void eachClientGetsSuggestionsFromTheirOwnWorkouts() {
        handler.handle(complete(ANA, MONDAY, "100", 5));
        var bob = new ClientId(UUID.randomUUID());

        handler.handle(complete(bob, MONDAY.plusSeconds(DAYS_3), "60", 5));

        // Bob's first workout: a hold at his own weight, and Ana's suggestion is untouched.
        assertThat(suggestions.findLatest(bob, BENCH.id()).orElseThrow().target())
                .isEqualTo(target("60", 5, ProgressionReason.HOLD));
        assertThat(suggestions.findLatest(ANA, BENCH.id()).orElseThrow().status())
                .isEqualTo(SuggestionStatus.PROPOSED);
    }

    // --- helpers

    /** Saves a completed workout with the bench at {@code benchKg} and the cable fly at 3 × 8 × 20 kg, all at RPE 8. */
    private WorkoutCompleted complete(ClientId client, Instant started, String benchKg, int benchReps) {
        var session = WorkoutSession.builder(client, started)
                .exercise(BENCH.id())
                    .warmupSet(Reps.of(10), Weight.of("40"))
                    .workingSet(Reps.of(benchReps), Weight.of(benchKg), Rpe.of("8"))
                    .workingSet(Reps.of(benchReps), Weight.of(benchKg), Rpe.of("8"))
                .exercise(CABLE_FLY.id())
                    .workingSet(Reps.of(8), Weight.of("20"), Rpe.of("8"))
                    .workingSet(Reps.of(8), Weight.of("20"), Rpe.of("8"))
                .build();
        var event = session.complete(started.plusSeconds(3600)).orElseThrow();
        sessions.save(session);   // as CompleteWorkoutHandler does before the event is published
        return event;
    }

    private static NextTarget target(String kg, int reps, ProgressionReason reason) {
        return new NextTarget(Weight.of(kg), Reps.of(reps), reason);
    }
}
