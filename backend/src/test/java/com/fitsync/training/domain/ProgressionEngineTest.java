package com.fitsync.training.domain;

import static com.fitsync.training.domain.ProgressionFixtures.BENCH;
import static com.fitsync.training.domain.ProgressionFixtures.CABLE_FLY;
import static com.fitsync.training.domain.ProgressionFixtures.history;
import static com.fitsync.training.domain.ProgressionFixtures.target;
import static com.fitsync.training.domain.ProgressionFixtures.workout;
import static com.fitsync.training.domain.ProgressionReason.DELOAD;
import static com.fitsync.training.domain.ProgressionReason.HOLD;
import static com.fitsync.training.domain.ProgressionReason.INCREASE;
import static com.fitsync.training.domain.ProgressionReason.TOO_HARD;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** FR-09: the engine from the outside, including a few weeks of double progression on a cable fly. */
class ProgressionEngineTest {

    private final ProgressionEngine engine = ProgressionEngine.standard();

    @Test
    void anEmptyOrWarmupOnlyHistoryGetsNoSuggestion() {
        var warmupOnly = workout(SetEntry.warmup(Reps.of(10), Weight.of("40")));

        assertThat(engine.suggest(BENCH, history(BENCH), new LinearProgression())).isEmpty();
        assertThat(engine.suggest(BENCH, history(BENCH, warmupOnly), new LinearProgression())).isEmpty();
    }

    @Test
    void warmupOnlyWorkoutsAreSkippedNotCountedAsStalls() {
        var warmupOnly = workout(SetEntry.warmup(Reps.of(10), Weight.of("40")));
        var history = history(BENCH, warmupOnly, workout("100", "8", 5, 5, 5), workout("100", "8", 5, 5, 5));

        assertThat(engine.suggest(BENCH, history, new LinearProgression())).contains(target("102.5", 5, INCREASE));
    }

    @Test
    void theHistoryMustBeAboutTheExercise() {
        assertThatThrownBy(() -> engine.suggest(CABLE_FLY, history(BENCH, workout("100", "8", 5)),
                new LinearProgression())).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void threeStalledSessionsGiveADeload() {
        var history = history(BENCH, workout("100", "9", 5, 5, 4), workout("100", "9", 5, 5, 4),
                workout("100", "9", 5, 5, 4), workout("100", "9", 5, 5, 4));

        assertThat(engine.suggest(BENCH, history, new LinearProgression())).contains(target("90", 5, DELOAD));
    }

    @Test
    void fewerRepsThanBeforeAtTheSameWeightAreNeverAnIncrease() {
        // 3 x 8 and then only 3 x 5, both at RPE 8: the target is still the 8 reps already done at 100 kg.
        var history = history(BENCH, workout("100", "8", 5, 5, 5), workout("100", "8", 8, 8, 8));

        assertThat(engine.suggest(BENCH, history, new LinearProgression())).contains(target("100", 8, TOO_HARD));
        assertThat(engine.suggest(BENCH, history, new RpeBasedProgression())).contains(target("100", 8, TOO_HARD));
    }

    @Test
    void repeatingTheWorseSessionDoesNotLowerTheTarget() {
        var history = history(BENCH, workout("100", "8", 5, 5, 5), workout("100", "8", 5, 5, 5),
                workout("100", "8", 8, 8, 8));

        assertThat(engine.suggest(BENCH, history, new LinearProgression())).contains(target("100", 8, TOO_HARD));
    }

    @Test
    void aNewWeightStartsWithItsOwnTarget() {
        // Back at 100 kg after a heavier workout: the 8 reps of weeks ago are not asked for again.
        var history = history(BENCH, workout("100", "8", 5, 5, 5), workout("100", "8", 5, 5, 5),
                workout("105", "9", 5, 5, 4), workout("100", "8", 8, 8, 8));

        assertThat(engine.suggest(BENCH, history, new LinearProgression())).contains(target("102.5", 5, INCREASE));
    }

    @Test
    void doubleProgressionClimbsTheRepsThenTheWeight() {
        // A client follows every suggestion, always at RPE 8: the reps climb 8 → 12, then the weight goes up.
        var strategy = new DoubleProgression();
        List<ExercisePerformance> log = new ArrayList<>();
        log.addFirst(workout("20", "8", 8, 8, 8));
        List<NextTarget> suggestions = new ArrayList<>();
        for (int week = 0; week < 6; week++) {
            var next = engine.suggest(CABLE_FLY, history(CABLE_FLY, log.toArray(ExercisePerformance[]::new)),
                    strategy).orElseThrow();
            suggestions.add(next);
            int r = next.reps().value();
            log.addFirst(workout(next.weight().kg().toPlainString(), "8", r, r, r));
        }

        assertThat(suggestions).containsExactly(
                target("20", 9, HOLD),
                target("20", 10, HOLD),
                target("20", 11, HOLD),
                target("20", 12, HOLD),
                target("20", 12, HOLD),         // one session of 3 × 12 is not enough yet...
                target("22.5", 8, INCREASE));   // ...two in a row are: the next step, back to 8 reps
    }
}
