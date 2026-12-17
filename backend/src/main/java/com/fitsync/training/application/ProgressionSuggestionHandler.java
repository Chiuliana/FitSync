package com.fitsync.training.application;

import com.fitsync.sharedkernel.DomainEventDispatcher;
import com.fitsync.sharedkernel.DomainEventHandler;
import com.fitsync.training.domain.ClientGoals;
import com.fitsync.training.domain.ExerciseHistory;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.GoalProfileFactory;
import com.fitsync.training.domain.ExerciseRepository;
import com.fitsync.training.domain.ProgressionEngine;
import com.fitsync.training.domain.ProgressionSuggestion;
import com.fitsync.training.domain.ProgressionSuggestionRepository;
import com.fitsync.training.domain.WorkoutCompleted;
import com.fitsync.training.domain.WorkoutSessionRepository;

/**
 * <b>Observer pattern, a concrete observer</b>: when a workout is completed, proposes the next target of every trained
 * exercise (FR-09; specification, section 7, the flow: {@code WorkoutCompleted} → {@code ProgressionSuggestionHandler}
 * → {@code ProgressionSuggestion} (Proposed) → {@code ProgressionSuggested}).
 * <p>
 * For each exercise it reads the client's latest completed workouts with it, chooses the strategy (Strategy) and runs
 * the engine's rule chain (Chain of Responsibility). The newest suggestion replaces the previous one, which is kept as
 * {@code SUPERSEDED}.
 * <p>
 * Like {@link PersonalRecordDetector}, it runs inside the transaction of the completion: the workout and its
 * suggestions are saved together or not at all. Neither observer knows the other.
 */
public final class ProgressionSuggestionHandler implements DomainEventHandler<WorkoutCompleted> {

    /**
     * How many completed workouts the engine reads. The rules look back at most 4 workouts (3 stalled sessions need 4
     * performances); a few more cost nothing and leave room for the rules to grow.
     */
    static final int WORKOUTS_TO_ANALYSE = 8;

    private final WorkoutSessionRepository sessions;
    private final ExerciseRepository exercises;
    private final ProgressionSuggestionRepository suggestions;
    private final ProgressionEngine engine;
    private final ClientGoals goals;
    private final DomainEventDispatcher events;

    public ProgressionSuggestionHandler(WorkoutSessionRepository sessions, ExerciseRepository exercises,
                                        ProgressionSuggestionRepository suggestions, ProgressionEngine engine,
                                        ClientGoals goals, DomainEventDispatcher events) {
        this.sessions = sessions;
        this.exercises = exercises;
        this.suggestions = suggestions;
        this.engine = engine;
        this.goals = goals;
        this.events = events;
    }

    @Override
    public Class<WorkoutCompleted> eventType() {
        return WorkoutCompleted.class;
    }

    @Override
    public void handle(WorkoutCompleted event) {
        // Abstract Factory (pattern 4): the client's goal gives one factory, and every exercise of the workout gets
        // its strategy from that same factory, so the strategies always belong to one goal.
        var factory = goals.goalOf(event.clientId()).factory();
        for (var exerciseId : event.exercises()) {
            suggestNext(event, exerciseId, factory);
        }
    }

    private void suggestNext(WorkoutCompleted event, ExerciseId exerciseId, GoalProfileFactory factory) {
        // A session can only contain catalogue exercises (checked when the exercise was added), so it exists.
        var exercise = exercises.findById(exerciseId).orElseThrow(
                () -> new IllegalStateException("The exercise " + exerciseId + " is not in the catalogue"));
        // The completed workout is already saved, so it is the newest entry of the history.
        var history = ExerciseHistory.of(exerciseId,
                sessions.findCompletedWithExercise(event.clientId(), exerciseId, WORKOUTS_TO_ANALYSE));
        var strategy = factory.strategyFor(exercise);

        // The event lists only exercises with a working set, so the engine always has something to decide from.
        engine.suggest(exercise, history, strategy).ifPresent(target -> {
            suggestions.findLatestForChange(event.clientId(), exerciseId).ifPresent(previous -> {
                if (previous.supersede()) {
                    suggestions.save(previous);
                }
            });
            var suggestion = ProgressionSuggestion.propose(event.clientId(), exerciseId, target, event.sessionId(),
                    event.occurredOn());
            suggestions.save(suggestion);
            events.dispatchAll(suggestion.pullDomainEvents());
        });
    }
}
