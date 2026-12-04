package com.fitsync.training.infrastructure;

import com.fitsync.training.application.AddExerciseHandler;
import com.fitsync.sharedkernel.DomainEventDispatcher;
import com.fitsync.training.application.AddSetHandler;
import com.fitsync.training.application.CompleteWorkoutHandler;
import com.fitsync.training.application.EditSetHandler;
import com.fitsync.training.application.GetExerciseHistoryHandler;
import com.fitsync.training.application.GetSuggestionHandler;
import com.fitsync.training.application.ReviewSuggestionHandler;
import com.fitsync.training.application.ProgressionSuggestionHandler;
import com.fitsync.training.application.PersonalRecordDetector;
import com.fitsync.training.application.GetWorkoutHandler;
import com.fitsync.training.application.GetWorkoutHistoryHandler;
import com.fitsync.training.application.ListExercisesHandler;
import com.fitsync.training.application.RedoHandler;
import com.fitsync.training.application.RemoveSetHandler;
import com.fitsync.training.application.StartWorkoutHandler;
import com.fitsync.training.application.UndoHandler;
import com.fitsync.training.domain.ClientGoals;
import com.fitsync.training.domain.ExerciseRepository;
import com.fitsync.training.domain.PersonalRecordRepository;
import com.fitsync.training.domain.ProgressionEngine;
import com.fitsync.training.domain.ProgressionSuggestionRepository;
import com.fitsync.training.domain.SetValidationChain;
import com.fitsync.training.domain.WorkoutSessionRepository;
import java.time.Clock;
import com.fitsync.training.application.SaveExerciseHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Plugs the Training use cases into Spring. The handlers carry no Spring annotations, so they are declared here
 * with the adapters that implement their ports.
 */
@Configuration(proxyBeanMethods = false)
class TrainingConfiguration {

    @Bean
    ListExercisesHandler listExercisesHandler(ExerciseRepository exercises) {
        return new ListExercisesHandler(exercises);
    }

    @Bean
    StartWorkoutHandler startWorkoutHandler(WorkoutSessionRepository sessions, Clock clock) {
        return new StartWorkoutHandler(sessions, clock);
    }

    @Bean
    AddExerciseHandler addExerciseHandler(WorkoutSessionRepository sessions, ExerciseRepository exercises) {
        return new AddExerciseHandler(sessions, exercises);
    }

    /** The set validation chain (pattern 14) is built once, in its standard order, and given to the handler. */
    @Bean
    AddSetHandler addSetHandler(WorkoutSessionRepository sessions, ExerciseRepository exercises) {
        return new AddSetHandler(sessions, exercises, SetValidationChain.standard());
    }

    /** Editing a set runs the same validation chain as adding one (FR-07). */
    @Bean
    EditSetHandler editSetHandler(WorkoutSessionRepository sessions, ExerciseRepository exercises) {
        return new EditSetHandler(sessions, exercises, SetValidationChain.standard());
    }

    @Bean
    RemoveSetHandler removeSetHandler(WorkoutSessionRepository sessions) {
        return new RemoveSetHandler(sessions);
    }

    @Bean
    UndoHandler undoHandler(WorkoutSessionRepository sessions) {
        return new UndoHandler(sessions);
    }

    @Bean
    RedoHandler redoHandler(WorkoutSessionRepository sessions) {
        return new RedoHandler(sessions);
    }

    @Bean
    CompleteWorkoutHandler completeWorkoutHandler(WorkoutSessionRepository sessions, DomainEventDispatcher events,
                                                  Clock clock) {
        return new CompleteWorkoutHandler(sessions, events, clock);
    }

    /**
     * An observer of {@code WorkoutCompleted} (pattern 11). Declaring the bean is all it takes: the event dispatcher
     * collects every {@code DomainEventHandler} bean, and nothing else changes.
     */
    @Bean
    PersonalRecordDetector personalRecordDetector(WorkoutSessionRepository sessions, PersonalRecordRepository records,
                                                  DomainEventDispatcher events) {
        return new PersonalRecordDetector(sessions, records, events);
    }

    /**
     * The second observer of {@code WorkoutCompleted} (pattern 11): it runs the progression engine, built once with the
     * rule chain in its standard order (pattern 14), for every trained exercise (FR-09), with the progression
     * strategies of the client's goal (Abstract Factory, pattern 4).
     */
    @Bean
    ProgressionSuggestionHandler progressionSuggestionHandler(WorkoutSessionRepository sessions,
                                                              ExerciseRepository exercises,
                                                              ProgressionSuggestionRepository suggestions,
                                                              ClientGoals goals, DomainEventDispatcher events) {
        return new ProgressionSuggestionHandler(sessions, exercises, suggestions, ProgressionEngine.standard(), goals,
                events);
    }

    @Bean
    ReviewSuggestionHandler reviewSuggestionHandler(ProgressionSuggestionRepository suggestions,
                                                    ExerciseRepository exercises, Clock clock) {
        return new ReviewSuggestionHandler(suggestions, exercises, clock);
    }

    @Bean
    GetSuggestionHandler getSuggestionHandler(ProgressionSuggestionRepository suggestions,
                                              ExerciseRepository exercises) {
        return new GetSuggestionHandler(suggestions, exercises);
    }

    @Bean
    GetExerciseHistoryHandler getExerciseHistoryHandler(WorkoutSessionRepository sessions,
                                                        PersonalRecordRepository records,
                                                        ExerciseRepository exercises) {
        return new GetExerciseHistoryHandler(sessions, records, exercises);
    }

    @Bean
    GetWorkoutHandler getWorkoutHandler(WorkoutSessionRepository sessions) {
        return new GetWorkoutHandler(sessions);
    }

    @Bean
    GetWorkoutHistoryHandler getWorkoutHistoryHandler(WorkoutSessionRepository sessions, Clock clock) {
        return new GetWorkoutHistoryHandler(sessions, clock);
    }

    @Bean
    SaveExerciseHandler saveExerciseHandler(ExerciseRepository exercises) {
        return new SaveExerciseHandler(exercises);
    }
}
