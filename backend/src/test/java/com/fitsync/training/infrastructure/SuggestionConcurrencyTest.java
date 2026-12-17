package com.fitsync.training.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.Result;
import com.fitsync.training.application.AddExerciseCommand;
import com.fitsync.training.application.AddSetCommand;
import com.fitsync.training.application.CompleteWorkoutCommand;
import com.fitsync.training.application.ReviewSuggestionHandler;
import com.fitsync.training.application.ReviewSuggestionRequest;
import com.fitsync.training.application.StartWorkoutCommand;
import com.fitsync.training.application.SuggestionView;
import com.fitsync.training.domain.ClientId;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.ProgressionSuggestion;
import com.fitsync.training.domain.ProgressionSuggestionId;
import com.fitsync.training.domain.SuggestionStatus;
import com.fitsync.training.domain.TrainingErrors;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * A coach reviews a suggestion while the client completes the next workout (FR-18): the second one waits, then decides
 * on what the first one saved. Without the lock, the completion would save its old copy over the coach's decision.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class SuggestionConcurrencyTest {

    private static final UUID BENCH = UUID.fromString("e0000000-0000-0000-0000-000000000002"); // seeded

    @Autowired
    CommandDispatcher commands;

    @Autowired
    ReviewSuggestionHandler reviews;

    @Autowired
    JpaProgressionSuggestionRepository suggestions;

    @Autowired
    PlatformTransactionManager transactions;

    @Autowired
    EntityManager entityManager;

    private final UUID ana = UUID.randomUUID();
    private ProgressionSuggestionId first;
    private UUID nextWorkout;

    @BeforeEach
    void aProposedSuggestionAndTheNextWorkoutReadyToComplete() {
        commands.dispatch(new CompleteWorkoutCommand(ana, workoutWithASet())).orElseThrow();
        first = latest().id();
        nextWorkout = workoutWithASet();
    }

    @Test
    void theCoachsDecisionSurvivesAWorkoutCompletedAtTheSameMoment() throws Exception {
        whileUncommitted(this::modify, () -> commands.dispatch(new CompleteWorkoutCommand(ana, nextWorkout)));

        var reviewed = suggestions.findById(first).orElseThrow();
        assertThat(reviewed.status()).isEqualTo(SuggestionStatus.MODIFIED);
        assertThat(reviewed.coachTarget()).isPresent();
        assertThat(latest().status()).isEqualTo(SuggestionStatus.PROPOSED);      // and the new workout has its own
    }

    @Test
    void reviewingASuggestionTheNewWorkoutHasReplacedIsRefused() throws Exception {
        var refused = whileUncommitted(() -> commands.dispatch(new CompleteWorkoutCommand(ana, nextWorkout)),
                () -> new TransactionTemplate(transactions).execute(_ -> modify()));

        assertThat(refused).isEqualTo(Result.failure(TrainingErrors.SUGGESTION_ALREADY_REVIEWED));
        assertThat(suggestions.findById(first).orElseThrow().status()).isEqualTo(SuggestionStatus.SUPERSEDED);
    }

    /** Runs {@code first}, then {@code second} in another thread, which must wait until the first one commits. */
    private <T> T whileUncommitted(Runnable first, Supplier<T> second) throws Exception {
        CompletableFuture<T> waiting = new TransactionTemplate(transactions).execute(_ -> {
            first.run();
            entityManager.flush();
            var started = CompletableFuture.supplyAsync(second);
            assertThatThrownBy(() -> started.get(1, TimeUnit.SECONDS)).isInstanceOf(TimeoutException.class);
            return started;
        });
        return waiting.get(10, TimeUnit.SECONDS);
    }

    private Result<SuggestionView> modify() {
        return reviews.review(new ReviewSuggestionRequest(ana, first.value(), "MODIFY", new BigDecimal("77.5"), 6));
    }

    private ProgressionSuggestion latest() {
        return suggestions.findLatest(new ClientId(ana), new ExerciseId(BENCH)).orElseThrow();
    }

    private UUID workoutWithASet() {
        var workout = commands.dispatch(new StartWorkoutCommand(ana, null)).orElseThrow().id();
        var bench = commands.dispatch(new AddExerciseCommand(ana, workout, BENCH)).orElseThrow()
                .exercises().getFirst().id();
        commands.dispatch(new AddSetCommand(ana, workout, bench, 5, new BigDecimal("80"), new BigDecimal("8"), false))
                .orElseThrow();
        return workout;
    }
}
