package com.fitsync.training.domain;

import static com.fitsync.training.domain.ProgressionFixtures.BENCH;
import static com.fitsync.training.domain.ProgressionFixtures.CABLE_FLY;
import static com.fitsync.training.domain.ProgressionFixtures.context;
import static com.fitsync.training.domain.ProgressionFixtures.set;
import static com.fitsync.training.domain.ProgressionFixtures.target;
import static com.fitsync.training.domain.ProgressionFixtures.workout;
import static com.fitsync.training.domain.ProgressionReason.DELOAD;
import static com.fitsync.training.domain.ProgressionReason.HOLD;
import static com.fitsync.training.domain.ProgressionReason.INCREASE;
import static com.fitsync.training.domain.ProgressionReason.TOO_HARD;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** FR-09: each progression rule tested alone, with hand-built histories (specification, section 7). */
class ProgressionRulesTest {

    private final LinearProgression linear = new LinearProgression();
    private final DoubleProgression doubleProgression = new DoubleProgression();

    // --- 1. deload

    @Test
    void threeStalledSessionsMeanADeloadOfTenPercent() {
        var context = context(BENCH, linear,
                workout("100", "9", 5, 5, 4),
                workout("100", "9", 5, 5, 4),
                workout("100", "9", 5, 5, 5),
                workout("100", "9", 5, 5, 5));   // the session the three stalls are compared with

        assertThat(context.history().stalledSessions()).isEqualTo(3);
        assertThat(new DeloadRule().tryApply(context)).contains(target("90", 5, DELOAD));
    }

    @Test
    void aDeloadIsRoundedDownToTheStep() {
        // 102.5 × 0.9 = 92.25 kg, which cannot be loaded with 2.5 kg steps: 90 kg.
        var stalled = workout("102.5", "9", 5, 5, 5);
        var context = context(BENCH, linear, stalled, workout("102.5", "9", 5, 5, 5),
                workout("102.5", "9", 5, 5, 5), workout("102.5", "9", 5, 5, 5));

        assertThat(new DeloadRule().tryApply(context)).contains(target("90", 5, DELOAD));
    }

    @Test
    void twoStalledSessionsAreNotYetADeload() {
        var context = context(BENCH, linear, workout("100", "9", 5, 5, 5), workout("100", "9", 5, 5, 5),
                workout("100", "9", 5, 5, 5));

        assertThat(context.history().stalledSessions()).isEqualTo(2);
        assertThat(new DeloadRule().tryApply(context)).isEmpty();
    }

    @Test
    void moreRepsOrMoreWeightIsProgressAndALighterSessionStartsAgain() {
        var moreReps = context(BENCH, linear, workout("100", "9", 5, 5, 5), workout("100", "9", 5, 5, 4),
                workout("100", "9", 5, 5, 4), workout("100", "9", 5, 5, 4));
        var afterDeload = context(BENCH, linear, workout("90", "8", 5, 5, 5), workout("100", "9", 5, 5, 4),
                workout("100", "9", 5, 5, 4), workout("100", "9", 5, 5, 4));

        assertThat(moreReps.history().stalledSessions()).isZero();
        assertThat(afterDeload.history().stalledSessions()).isZero();   // no deload right after a deload
        assertThat(new DeloadRule().tryApply(afterDeload)).isEmpty();
    }

    // --- 2. too hard

    @Test
    void anRpeOfNineAndAHalfKeepsTheWeight() {
        var context = context(BENCH, linear, workout(set(5, "100", "8"), set(5, "100", "9.5")));

        assertThat(new TooHardRule().tryApply(context)).contains(target("100", 5, TOO_HARD));
    }

    @Test
    void fallingShortOfTheRangeKeepsTheWeight() {
        var context = context(CABLE_FLY, doubleProgression, workout("20", "8", 9, 8, 7));

        assertThat(new TooHardRule().tryApply(context)).contains(target("20", 8, TOO_HARD));
    }

    @Test
    void aHardButCompleteSessionIsNotTooHard() {
        var context = context(CABLE_FLY, doubleProgression, workout("20", "9", 10, 9, 8));

        assertThat(new TooHardRule().tryApply(context)).isEmpty();
    }

    // --- 3. increase

    @Test
    void twoSessionsOnTargetAtRpeEightAreAnIncrease() {
        var context = context(BENCH, linear, workout("100", "8", 5, 5, 5), workout("100", "7.5", 5, 5, 5));

        assertThat(new IncreaseRule().tryApply(context)).contains(target("102.5", 5, INCREASE));
    }

    @Test
    void oneGoodSessionIsNotEnough() {
        var onlyOne = context(BENCH, linear, workout("100", "8", 5, 5, 5));
        var previousNotOnTarget = context(BENCH, linear, workout("100", "8", 5, 5, 5), workout("100", "8", 5, 5, 4));
        var previousLighter = context(BENCH, linear, workout("100", "8", 5, 5, 5), workout("97.5", "8", 5, 5, 5));

        assertThat(new IncreaseRule().tryApply(onlyOne)).isEmpty();
        assertThat(new IncreaseRule().tryApply(previousNotOnTarget)).isEmpty();
        assertThat(new IncreaseRule().tryApply(previousLighter)).isEmpty();
    }

    @Test
    void anRpeAboveEightIsNotAnIncrease() {
        var context = context(BENCH, linear, workout("100", "8.5", 5, 5, 5), workout("100", "8", 5, 5, 5));

        assertThat(new IncreaseRule().tryApply(context)).isEmpty();
    }

    @Test
    void lighterBackOffSetsDoNotDecideTheIncrease() {
        // Top sets 5 × 100 kg; a back-off set of 3 × 80 kg does not count against the target.
        var session = workout(set(5, "100", "8"), set(5, "100", "8"), set(3, "80", "7"));
        var context = context(BENCH, linear, session, workout("100", "8", 5, 5));

        assertThat(new IncreaseRule().tryApply(context)).contains(target("102.5", 5, INCREASE));
    }

    // --- 4. hold

    @Test
    void holdKeepsTheWeightAndAimsForOneMoreRep() {
        var context = context(CABLE_FLY, doubleProgression, workout("20", "8", 10, 10, 9));

        assertThat(new HoldRule().tryApply(context)).contains(target("20", 10, HOLD));
    }

    @Test
    void holdNeverAimsAboveTheTopOfTheRange() {
        var context = context(CABLE_FLY, doubleProgression, workout("20", "9", 12, 12, 12));

        assertThat(new HoldRule().tryApply(context)).contains(target("20", 12, HOLD));
    }
}
