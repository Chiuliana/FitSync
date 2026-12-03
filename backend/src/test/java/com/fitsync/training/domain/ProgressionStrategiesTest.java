package com.fitsync.training.domain;

import static com.fitsync.training.domain.ProgressionFixtures.BENCH;
import static com.fitsync.training.domain.ProgressionFixtures.CABLE_FLY;
import static com.fitsync.training.domain.ProgressionFixtures.CHEST_PRESS_MACHINE;
import static com.fitsync.training.domain.ProgressionFixtures.SQUAT;
import static com.fitsync.training.domain.ProgressionFixtures.context;
import static com.fitsync.training.domain.ProgressionFixtures.history;
import static com.fitsync.training.domain.ProgressionFixtures.target;
import static com.fitsync.training.domain.ProgressionFixtures.workout;
import static com.fitsync.training.domain.ProgressionReason.INCREASE;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Strategy pattern (pattern 10), FR-09: the same successful history, three ways of going up. The rules never change;
 * only the strategy object does.
 */
class ProgressionStrategiesTest {

    private final LinearProgression linear = new LinearProgression();
    private final DoubleProgression doubleProgression = new DoubleProgression();
    private final RpeBasedProgression rpeBased = new RpeBasedProgression();

    // --- linear

    @Test
    void linearAddsTwoAndAHalfKiloForTheUpperBodyAndKeepsTheReps() {
        var context = context(BENCH, linear, workout("100", "8", 5, 5, 5), workout("100", "8", 5, 5, 5));

        assertThat(linear.repRange(context.history())).isEqualTo(RepRange.exactly(5));
        assertThat(linear.increase(context)).isEqualTo(target("102.5", 5, INCREASE));
    }

    @Test
    void linearAddsFiveKiloForTheLegs() {
        var context = context(SQUAT, linear, workout("120", "7.5", 5, 5, 5), workout("120", "8", 5, 5, 5));

        assertThat(linear.increase(context)).isEqualTo(target("125", 5, INCREASE));
    }

    @Test
    void linearRoundsTheIncreaseUpToTheExercisesStep() {
        // Upper body is +2.5 kg, but this machine moves in 5 kg steps: 2.5 kg cannot be loaded, so +5 kg.
        var context = context(CHEST_PRESS_MACHINE, linear, workout("60", "8", 8, 8), workout("60", "8", 8, 8));

        assertThat(linear.increase(context)).isEqualTo(target("65", 8, INCREASE));
    }

    @Test
    void linearAimsForTheMostRepsOfATopSetInTheLatestWorkout() {
        var history = history(BENCH, workout("100", "9", 6, 5, 4));

        assertThat(linear.repRange(history)).isEqualTo(RepRange.exactly(6));
    }

    // --- double progression

    @Test
    void doubleProgressionWorksInTheEightToTwelveRange() {
        assertThat(doubleProgression.repRange(history(CABLE_FLY, workout("20", "8", 10, 9, 9))))
                .isEqualTo(new RepRange(8, 12));
    }

    @Test
    void doubleProgressionAddsTheSmallestStepAndGoesBackToEightReps() {
        var context = context(CABLE_FLY, doubleProgression, workout("20", "8", 12, 12, 12),
                workout("20", "7", 12, 12, 12));

        assertThat(doubleProgression.increase(context)).isEqualTo(target("22.5", 8, INCREASE));
    }

    // --- RPE-based

    @Test
    void rpeBasedGoesUpMoreWhenTheSetsFeltEasier() {
        // Average RPE 6: 2 points below 8, so about 8% heavier: 100 × 1.08 = 108, rounded up to the step = 110.
        var context = context(BENCH, rpeBased, workout("100", "6", 5, 5, 5), workout("100", "7", 5, 5, 5));

        assertThat(rpeBased.increase(context)).isEqualTo(target("110", 5, INCREASE));
    }

    @Test
    void rpeBasedGoesUpAtLeastOneStep() {
        // RPE 8 exactly: the formula says +0%, but two good sessions in a row earn at least one step.
        var context = context(BENCH, rpeBased, workout("100", "8", 5, 5, 5), workout("100", "8", 5, 5, 5));

        assertThat(rpeBased.increase(context)).isEqualTo(target("102.5", 5, INCREASE));
    }

    // --- the point of the pattern

    @Test
    void swappingTheStrategyChangesHowMuchButNotTheRules() {
        var log = new ExercisePerformance[] {workout("100", "6", 12, 12, 12), workout("100", "6", 12, 12, 12)};
        var engine = ProgressionEngine.standard();

        assertThat(engine.suggest(BENCH, history(BENCH, log), linear)).contains(target("102.5", 12, INCREASE));
        assertThat(engine.suggest(BENCH, history(BENCH, log), doubleProgression)).contains(target("102.5", 8, INCREASE));
        assertThat(engine.suggest(BENCH, history(BENCH, log), rpeBased)).contains(target("110", 12, INCREASE));
    }
}
