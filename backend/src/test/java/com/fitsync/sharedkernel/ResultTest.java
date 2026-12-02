package com.fitsync.sharedkernel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import org.junit.jupiter.api.Test;

class ResultTest {

    @Test
    void mapTransformsTheValueOfASuccess() {
        Result<Integer> reps = Result.success(8);

        assertThat(reps.map(r -> r + 1)).isEqualTo(Result.success(9));
    }

    @Test
    void mapPassesAFailureOnUnchanged() {
        Result<Integer> reps = Result.failure("set.reps.negative", "Reps cannot be negative");

        Result<Integer> mapped = reps.map(r -> r + 1);

        assertThat(mapped.isSuccess()).isFalse();
        assertThat(mapped).isEqualTo(Result.failure("set.reps.negative", "Reps cannot be negative"));
    }

    @Test
    void flatMapRunsTheNextStepAfterASuccess() {
        Result<Integer> reps = Result.success(8);

        assertThat(reps.flatMap(r -> Result.success("8 reps"))).isEqualTo(Result.success("8 reps"));
        assertThat(reps.flatMap(r -> Result.failure("set.too-many", "Too many reps")).isSuccess()).isFalse();
    }

    @Test
    void flatMapStopsAtTheFirstFailure() {
        Result<Integer> reps = Result.failure("set.reps.negative", "Reps cannot be negative");
        var nextStepRan = new boolean[] {false};

        Result<String> chained = reps.flatMap(r -> {
            nextStepRan[0] = true;
            return Result.success("never");
        });

        assertThat(nextStepRan[0]).isFalse();
        assertThat(chained).isEqualTo(Result.failure("set.reps.negative", "Reps cannot be negative"));
    }

    @Test
    void firstFailureReturnsTheErrorOfTheFirstFailedResultInOrder() {
        Result<Integer> height = Result.success(175);
        Result<String> goal = Result.failure("goal.unknown", "Unknown goal");
        Result<String> sex = Result.failure("sex.unknown", "Unknown sex");

        assertThat(Result.firstFailure(height, goal, sex)).contains(new DomainError("goal.unknown", "Unknown goal"));
        assertThat(Result.firstFailure(height, Result.success("CUT"))).isEmpty();
    }

    @Test
    void orElseThrowGivesTheValueOfASuccessAndRefusesAFailure() {
        assertThat(Result.success(8).orElseThrow()).isEqualTo(8);
        assertThatIllegalStateException()
                .isThrownBy(() -> Result.failure("goal.unknown", "Unknown goal").orElseThrow())
                .withMessageContaining("goal.unknown");
    }

    @Test
    void callersHandleBothCasesWithAnExhaustiveSwitch() {
        Result<Integer> result = Result.failure("challenge.not-active", "The challenge has finished");

        String message = switch (result) {
            case Result.Success<Integer>(Integer value) -> "saved " + value;
            case Result.Failure<Integer>(DomainError error) -> "rejected: " + error.code();
        };

        assertThat(message).isEqualTo("rejected: challenge.not-active");
    }

    @Test
    void aFailureMustCarryAnError() {
        assertThatNullPointerException().isThrownBy(() -> Result.failure((DomainError) null));
    }
}
