package com.fitsync.training.domain;

import static com.fitsync.training.domain.ProgressionFixtures.BENCH;
import static com.fitsync.training.domain.ProgressionFixtures.CABLE_FLY;
import static com.fitsync.training.domain.ProgressionFixtures.context;
import static com.fitsync.training.domain.ProgressionFixtures.target;
import static com.fitsync.training.domain.ProgressionFixtures.workout;
import static com.fitsync.training.domain.ProgressionReason.DELOAD;
import static com.fitsync.training.domain.ProgressionReason.HOLD;
import static com.fitsync.training.domain.ProgressionReason.INCREASE;
import static com.fitsync.training.domain.ProgressionReason.TOO_HARD;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Chain of Responsibility pattern (pattern 14), FR-09: the rules are asked in order and the first that applies
 * answers. Each test builds a history where two rules could apply, to show which one wins.
 */
class ProgressionChainTest {

    private final ProgressionRule chain = ProgressionChain.standard();
    private final LinearProgression linear = new LinearProgression();
    private final DoubleProgression doubleProgression = new DoubleProgression();

    @Test
    void deloadComesFirstEvenWhenTheLastSessionWasAlsoTooHard() {
        var context = context(BENCH, linear,
                workout("100", "10", 5, 5, 5), workout("100", "10", 5, 5, 5),
                workout("100", "10", 5, 5, 5), workout("100", "10", 5, 5, 5));

        assertThat(chain.evaluate(context)).isEqualTo(target("90", 5, DELOAD));
    }

    @Test
    void tooHardComesBeforeIncrease() {
        // Two sessions on target, but one set of the latest felt like 9.5: no increase this time.
        var context = context(BENCH, linear,
                workout(ProgressionFixtures.set(5, "100", "8"), ProgressionFixtures.set(5, "100", "9.5")),
                workout("100", "8", 5, 5));

        assertThat(chain.evaluate(context)).isEqualTo(target("100", 5, TOO_HARD));
    }

    @Test
    void increaseComesBeforeHold() {
        var context = context(BENCH, linear, workout("100", "8", 5, 5, 5), workout("100", "8", 5, 5, 5));

        assertThat(chain.evaluate(context)).isEqualTo(target("102.5", 5, INCREASE));
    }

    @Test
    void holdAnswersWhenNoOtherRuleApplies() {
        var context = context(CABLE_FLY, doubleProgression, workout("20", "8", 10, 10, 9));

        assertThat(chain.evaluate(context)).isEqualTo(target("20", 10, HOLD));
    }

    @Test
    void aChainWithoutHoldStillAlwaysAnswers() {
        ProgressionRule onlyIncrease = new IncreaseRule();
        var context = context(CABLE_FLY, doubleProgression, workout("20", "8", 10, 10, 9));

        assertThat(onlyIncrease.evaluate(context)).isEqualTo(target("20", 10, HOLD));
    }

    @Test
    void eachCallBuildsANewChain() {
        assertThat(ProgressionChain.standard()).isNotSameAs(ProgressionChain.standard());
    }
}
