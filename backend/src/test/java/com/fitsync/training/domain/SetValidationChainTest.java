package com.fitsync.training.domain;

import static com.fitsync.training.domain.SetValidationRulesTest.context;
import static com.fitsync.training.domain.SetValidationRulesTest.exercise;
import static com.fitsync.training.domain.SetValidationRulesTest.warmup;
import static com.fitsync.training.domain.SetValidationRulesTest.working;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * The test of the Chain of Responsibility pattern (FR-05): the set passes the handlers in order, the first handler
 * that finds a problem stops the chain, and a set that breaks no rule comes out unchanged.
 */
class SetValidationChainTest {

    private static final Exercise BENCH = exercise(Equipment.BARBELL, "2.5");

    @Test
    void aValidSetPassesTheWholeChainUnchanged() {
        var set = working("100");

        var result = SetValidationChain.standard().validate(set, context(BENCH, warmup("60")));

        assertThat(result).isEqualTo(Result.success(set));
    }

    @Test
    void eachRuleOfTheStandardChainCanStopIt() {
        var chain = SetValidationChain.standard();

        assertThat(chain.validate(working("0"), context(BENCH)))
                .isEqualTo(Result.failure(TrainingErrors.SET_WEIGHT_REQUIRED));
        assertThat(chain.validate(working("101"), context(BENCH)))
                .isEqualTo(Result.failure(TrainingErrors.setWeightNotOnStep(BENCH.weightStep())));
        assertThat(chain.validate(warmup("100"), context(BENCH, working("100"))))
                .isEqualTo(Result.failure(TrainingErrors.SET_WARMUP_TOO_HEAVY));
    }

    @Test
    void theFirstProblemInChainOrderIsReported() {
        // 101 kg breaks both the step rule and the warm-up rule; the step rule comes first, so it answers.
        var result = SetValidationChain.standard().validate(warmup("101"), context(BENCH, working("100")));

        assertThat(result).isEqualTo(Result.failure(TrainingErrors.setWeightNotOnStep(BENCH.weightStep())));
    }

    @Test
    void handlersRunInTheOrderTheyAreLinkedAndStopAtTheFirstProblem() {
        var visited = new ArrayList<String>();
        var first = new Recording("first", visited, false);
        first.setNext(new Recording("second", visited, true))
                .setNext(new Recording("third", visited, false));

        var result = first.validate(working("100"), context(BENCH));

        assertThat(visited).containsExactly("first", "second");   // "third" never runs
        assertThat(result).isEqualTo(Result.failure(new DomainError("test.second", "second failed")));
    }

    /** A handler that writes down that it ran, and fails when told to. */
    private static final class Recording extends SetValidationHandler {

        private final String name;
        private final List<String> visited;
        private final boolean fails;

        Recording(String name, List<String> visited, boolean fails) {
            this.name = name;
            this.visited = visited;
            this.fails = fails;
        }

        @Override
        protected Optional<DomainError> check(SetEntry set, SetValidationContext context) {
            visited.add(name);
            return fails ? Optional.of(new DomainError("test." + name, name + " failed")) : Optional.empty();
        }
    }
}
