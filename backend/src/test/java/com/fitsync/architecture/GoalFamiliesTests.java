package com.fitsync.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.identity.domain.Goal;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * The two halves of the goal's Abstract Factory (pattern 4) match. Nutrition and Training may not share classes, so
 * each has its own {@code Goal} and its own factories, and the compiler cannot compare them. This test can: a goal
 * added to the profile but forgotten in one module fails the build, instead of giving a client one goal's calories
 * with another goal's training.
 */
class GoalFamiliesTests {

    @ParameterizedTest
    @EnumSource(Goal.class)
    void everyGoalOfTheProfileHasItsFamilyInBothModules(Goal goal) {
        var nutrition = com.fitsync.nutrition.domain.Goal.valueOf(goal.name());
        var training = com.fitsync.training.domain.Goal.valueOf(goal.name());

        assertThat(nutrition.factory().goal()).isEqualTo(nutrition);
        assertThat(training.factory().goal()).isEqualTo(training);
    }

    @Test
    void noModuleKnowsAGoalTheProfileDoesNotHave() {
        var names = Arrays.stream(Goal.values()).map(Enum::name).toList();

        assertThat(com.fitsync.nutrition.domain.Goal.values()).extracting(Enum::name).containsExactlyElementsOf(names);
        assertThat(com.fitsync.training.domain.Goal.values()).extracting(Enum::name).containsExactlyElementsOf(names);
    }
}
