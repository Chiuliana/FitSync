package com.fitsync.training.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Each rule of the set validation chain, tested alone. */
class SetValidationRulesTest {

    private static final Exercise BENCH = exercise(Equipment.BARBELL, "2.5");
    private static final Exercise PULL_UP = exercise(Equipment.BODYWEIGHT, "2.5");

    // --- WeightRequiredRule

    @Test
    void anExerciseWithExternalWeightNeedsMoreThanZeroKilograms() {
        var rule = new WeightRequiredRule();

        assertThat(rule.check(working("0"), context(BENCH))).contains(TrainingErrors.SET_WEIGHT_REQUIRED);
        assertThat(rule.check(working("60"), context(BENCH))).isEmpty();
    }

    @Test
    void aBodyweightExerciseMayHaveNoAddedWeight() {
        assertThat(new WeightRequiredRule().check(working("0"), context(PULL_UP))).isEmpty();
    }

    // --- WeightStepRule

    @Test
    void theWeightMustBeAMultipleOfTheExerciseStep() {
        var rule = new WeightStepRule();

        assertThat(rule.check(working("102.5"), context(BENCH))).isEmpty();
        assertThat(rule.check(working("101"), context(BENCH)))
                .hasValueSatisfying(error -> {
                    assertThat(error.code()).isEqualTo("training.set.weight-step");
                    assertThat(error.message()).contains("2.50 kg");
                });
    }

    @Test
    void theStepComesFromTheExercise() {
        var lateralRaise = exercise(Equipment.DUMBBELL, "1");

        assertThat(new WeightStepRule().check(working("7"), context(lateralRaise))).isEmpty();
        assertThat(new WeightStepRule().check(working("7"), context(BENCH))).isPresent();
    }

    // --- WarmupLighterRule

    @Test
    void aWarmupMustBeLighterThanTheHeaviestWorkingSet() {
        var rule = new WarmupLighterRule();
        var afterHundred = context(BENCH, working("90"), working("100"));

        assertThat(rule.check(warmup("97.5"), afterHundred)).isEmpty();
        assertThat(rule.check(warmup("100"), afterHundred)).contains(TrainingErrors.SET_WARMUP_TOO_HEAVY);
        assertThat(rule.check(warmup("110"), afterHundred)).contains(TrainingErrors.SET_WARMUP_TOO_HEAVY);
    }

    @Test
    void warmupsBeforeAnyWorkingSetAndWorkingSetsAlwaysPass() {
        var rule = new WarmupLighterRule();

        assertThat(rule.check(warmup("60"), context(BENCH, warmup("40")))).isEmpty();
        assertThat(rule.check(working("60"), context(BENCH, working("100")))).isEmpty();
    }

    // --- SetValidationContext

    @Test
    void theContextOfANewSetHoldsTheSetsAlreadyLogged() {
        var logged = working("100");
        var session = WorkoutSession.builder(new ClientId(UUID.randomUUID()), Instant.EPOCH)
                .exercise(BENCH.id()).set(logged)
                .build();

        var context = SetValidationContext.forNewSet(BENCH, session.exercises().getFirst());

        assertThat(context.otherSets()).containsExactly(logged);
    }

    @Test
    void theContextRefusesACatalogueExerciseThatDoesNotMatch() {
        var session = WorkoutSession.builder(new ClientId(UUID.randomUUID()), Instant.EPOCH)
                .exercise(BENCH.id())
                .build();

        assertThatIllegalArgumentException()
                .isThrownBy(() -> SetValidationContext.forNewSet(PULL_UP, session.exercises().getFirst()));
    }

    // --- helpers

    static Exercise exercise(Equipment equipment, String step) {
        return Exercise.of(new ExerciseId(UUID.randomUUID()), "Test " + equipment, MuscleGroup.CHEST, equipment,
                ExerciseType.COMPOUND, Weight.of(step));
    }

    static SetEntry working(String kg) {
        return SetEntry.working(Reps.of(5), Weight.of(kg), Rpe.of("8"));
    }

    static SetEntry warmup(String kg) {
        return SetEntry.warmup(Reps.of(10), Weight.of(kg));
    }

    static SetValidationContext context(Exercise exercise, SetEntry... otherSets) {
        return new SetValidationContext(exercise, List.of(otherSets));
    }
}
