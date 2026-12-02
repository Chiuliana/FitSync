package com.fitsync.training.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.sharedkernel.Result;
import com.fitsync.training.application.TrainingFakes.InMemoryExerciseRepository;
import com.fitsync.training.application.TrainingFakes.InMemoryWorkoutSessionRepository;
import com.fitsync.training.domain.ClientId;
import com.fitsync.training.domain.Equipment;
import com.fitsync.training.domain.Exercise;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.ExerciseType;
import com.fitsync.training.domain.MuscleGroup;
import com.fitsync.training.domain.SessionExerciseId;
import com.fitsync.training.domain.SetValidationChain;
import com.fitsync.training.domain.TrainingErrors;
import com.fitsync.training.domain.Weight;
import com.fitsync.training.domain.WorkoutSession;
import com.fitsync.training.domain.WorkoutSessionId;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-05 use cases in plain Java, with in-memory ports and a fixed clock. */
class WorkoutHandlersTest {

    private static final Instant NOW = Instant.parse("2026-12-02T17:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final Exercise BENCH = Exercise.of(new ExerciseId(UUID.randomUUID()), "Barbell Bench Press",
            MuscleGroup.CHEST, Equipment.BARBELL, ExerciseType.COMPOUND, Weight.of("2.5"));

    private final InMemoryWorkoutSessionRepository sessions = new InMemoryWorkoutSessionRepository();
    private final InMemoryExerciseRepository exercises = new InMemoryExerciseRepository(BENCH);
    private final StartWorkoutHandler start = new StartWorkoutHandler(sessions, CLOCK);
    private final AddExerciseHandler addExercise = new AddExerciseHandler(sessions, exercises);
    private final AddSetHandler addSet = new AddSetHandler(sessions, exercises, SetValidationChain.standard());
    private final GetWorkoutHandler get = new GetWorkoutHandler(sessions);
    private final UUID ana = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();

    // --- start

    @Test
    void startsAnEmptyWorkoutNowForTheClient() {
        var workout = start.handle(new StartWorkoutCommand(ana, "Push day")).orElseThrow();

        assertThat(workout.startedAt()).isEqualTo(NOW);
        assertThat(workout.completedAt()).isNull();
        assertThat(workout.notes()).isEqualTo("Push day");
        assertThat(workout.exercises()).isEmpty();
        var saved = sessions.saved.get(new WorkoutSessionId(workout.id()));
        assertThat(saved.isOwnedBy(new ClientId(ana))).isTrue();
    }

    @Test
    void refusesNotesThatAreTooLongAndSavesNothing() {
        var notes = "x".repeat(WorkoutSession.MAX_NOTES_LENGTH + 1);

        assertThat(start.handle(new StartWorkoutCommand(ana, notes)))
                .isEqualTo(Result.failure(TrainingErrors.WORKOUT_NOTES_TOO_LONG));
        assertThat(sessions.saved).isEmpty();
    }

    // --- add exercise

    @Test
    void addsACatalogueExerciseAndSavesTheWorkout() {
        var workoutId = startWorkout(ana);

        var workout = addExercise.handle(new AddExerciseCommand(ana, workoutId, BENCH.id().value())).orElseThrow();

        assertThat(workout.exercises()).singleElement()
                .satisfies(exercise -> assertThat(exercise.exerciseId()).isEqualTo(BENCH.id().value()));
        assertThat(get.handle(new GetWorkoutQuery(ana, workoutId)).orElseThrow().exercises()).hasSize(1);
        assertThat(sessions.lockedForChange).containsExactly(new WorkoutSessionId(workoutId));
    }

    @Test
    void refusesAnExerciseThatIsNotInTheCatalogue() {
        var workoutId = startWorkout(ana);

        assertThat(addExercise.handle(new AddExerciseCommand(ana, workoutId, UUID.randomUUID())))
                .isEqualTo(Result.failure(TrainingErrors.EXERCISE_NOT_FOUND));
        assertThat(addExercise.handle(new AddExerciseCommand(ana, workoutId, null)))
                .isEqualTo(Result.failure(TrainingErrors.EXERCISE_NOT_FOUND));
    }

    // --- add set

    @Test
    void logsAValidSetUnderItsExercise() {
        var workoutId = startWorkout(ana);
        var benchInWorkout = addBench(ana, workoutId);

        var workout = addSet.handle(set(ana, workoutId, benchInWorkout, 5, "100", "8", false)).orElseThrow();

        var logged = workout.exercises().getFirst().sets();
        assertThat(logged).singleElement().satisfies(set -> {
            assertThat(set.reps()).isEqualTo(5);
            assertThat(set.weightKg()).isEqualByComparingTo("100");
            assertThat(set.rpe()).isEqualByComparingTo("8");
            assertThat(set.warmup()).isFalse();
        });
        assertThat(get.handle(new GetWorkoutQuery(ana, workoutId)).orElseThrow().exercises().getFirst().sets())
                .hasSize(1);
    }

    @Test
    void aTypingMistakeIsReportedBeforeAnythingIsLoaded() {
        var workoutId = startWorkout(ana);
        var benchInWorkout = addBench(ana, workoutId);
        sessions.lockedForChange.clear();

        assertThat(addSet.handle(set(ana, workoutId, benchInWorkout, 0, "100", "8", false)))
                .isEqualTo(Result.failure(TrainingErrors.SET_REPS_INVALID));
        assertThat(sessions.lockedForChange).isEmpty();
    }

    @Test
    void theValidationChainRunsWithTheExerciseOfTheSet() {
        var workoutId = startWorkout(ana);
        var benchInWorkout = addBench(ana, workoutId);
        int savesBefore = sessions.saves;

        assertThat(addSet.handle(set(ana, workoutId, benchInWorkout, 5, "101", "8", false)))
                .isEqualTo(Result.failure(TrainingErrors.setWeightNotOnStep(BENCH.weightStep())));
        assertThat(sessions.saves).isEqualTo(savesBefore);
    }

    @Test
    void refusesASetForAnExerciseThatIsNotInTheWorkout() {
        var workoutId = startWorkout(ana);

        assertThat(addSet.handle(set(ana, workoutId, UUID.randomUUID(), 5, "100", "8", false)))
                .isEqualTo(Result.failure(TrainingErrors.SESSION_EXERCISE_NOT_FOUND));
        assertThat(addSet.handle(set(ana, workoutId, null, 5, "100", "8", false)))
                .isEqualTo(Result.failure(TrainingErrors.SESSION_EXERCISE_NOT_FOUND));
    }

    @Test
    void aCompletedWorkoutCannotGetNewSets() {
        var exerciseId = SessionExerciseId.newId();
        var completed = WorkoutSession.builder(new ClientId(ana), NOW)
                .completedAt(NOW.plusSeconds(3600))
                .exercise(exerciseId, BENCH.id())
                .build();
        sessions.save(completed);

        assertThat(addSet.handle(set(ana, completed.id().value(), exerciseId.value(), 5, "100", "8", false)))
                .isEqualTo(Result.failure(TrainingErrors.WORKOUT_COMPLETED));
    }

    // --- ownership (NFR-02)

    @Test
    void anotherClientsWorkoutIsNotFoundForReadingOrChanging() {
        var anasWorkout = startWorkout(ana);
        var benchInWorkout = addBench(ana, anasWorkout);

        assertThat(get.handle(new GetWorkoutQuery(bob, anasWorkout)))
                .isEqualTo(Result.failure(TrainingErrors.WORKOUT_NOT_FOUND));
        assertThat(addExercise.handle(new AddExerciseCommand(bob, anasWorkout, BENCH.id().value())))
                .isEqualTo(Result.failure(TrainingErrors.WORKOUT_NOT_FOUND));
        assertThat(addSet.handle(set(bob, anasWorkout, benchInWorkout, 5, "100", "8", false)))
                .isEqualTo(Result.failure(TrainingErrors.WORKOUT_NOT_FOUND));
    }

    @Test
    void anUnknownWorkoutIsNotFound() {
        assertThat(get.handle(new GetWorkoutQuery(ana, UUID.randomUUID())))
                .isEqualTo(Result.failure(TrainingErrors.WORKOUT_NOT_FOUND));
    }

    // --- helpers

    private UUID startWorkout(UUID client) {
        return start.handle(new StartWorkoutCommand(client, null)).orElseThrow().id();
    }

    private UUID addBench(UUID client, UUID workoutId) {
        return addExercise.handle(new AddExerciseCommand(client, workoutId, BENCH.id().value()))
                .orElseThrow().exercises().getLast().id();
    }

    private static AddSetCommand set(UUID client, UUID workoutId, UUID sessionExerciseId, int reps, String kg,
                                     String rpe, boolean warmup) {
        return new AddSetCommand(client, workoutId, sessionExerciseId, reps, new BigDecimal(kg),
                rpe == null ? null : new BigDecimal(rpe), warmup);
    }
}
