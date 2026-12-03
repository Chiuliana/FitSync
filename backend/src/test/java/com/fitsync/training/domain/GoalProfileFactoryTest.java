package com.fitsync.training.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

/**
 * Abstract Factory pattern (pattern 4), Training's half, FR-09: each goal's factory creates a matching family of
 * progression strategies, and the client of the factory never chooses a strategy one by one.
 */
class GoalProfileFactoryTest {

    @Test
    void eachGoalCreatesItsOwnFamily() {
        //                         compound lifts            isolation lifts
        assertFamily(Goal.CUT,      RpeBasedProgression.class, DoubleProgression.class);   // effort-led in a deficit
        assertFamily(Goal.BULK,     LinearProgression.class,   DoubleProgression.class);   // the specification's table
        assertFamily(Goal.MAINTAIN, DoubleProgression.class,   DoubleProgression.class);   // reps before weight
    }

    @Test
    void theFactoryGivesTheProductForTheExercisesType() {
        var cut = new CutProfileFactory();

        assertThat(cut.strategyFor(ProgressionFixtures.BENCH)).isInstanceOf(RpeBasedProgression.class);     // compound
        assertThat(cut.strategyFor(ProgressionFixtures.CABLE_FLY)).isInstanceOf(DoubleProgression.class);   // isolation
    }

    @Test
    void everyGoalHasAFactoryThatBelongsToIt() {
        assertThat(Goal.values()).allSatisfy(goal -> assertThat(goal.factory().goal()).isEqualTo(goal));
        assertThat(Goal.DEFAULT).isEqualTo(Goal.MAINTAIN);
    }

    @Test
    void theFamiliesReallyDiffer() {
        // The same bench press gets a different strategy under each goal: the factory, not the exercise, decides.
        var strategies = Arrays.stream(Goal.values())
                .map(goal -> goal.factory().strategyFor(ProgressionFixtures.BENCH).getClass())
                .distinct()
                .toList();

        assertThat(strategies).hasSize(3);
    }

    private static void assertFamily(Goal goal, Class<?> compound, Class<?> isolation) {
        var factory = goal.factory();
        assertThat(factory.compoundStrategy()).as(goal + " compound").isInstanceOf(compound);
        assertThat(factory.isolationStrategy()).as(goal + " isolation").isInstanceOf(isolation);
    }
}
