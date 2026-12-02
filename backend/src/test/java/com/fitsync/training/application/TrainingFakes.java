package com.fitsync.training.application;

import com.fitsync.sharedkernel.DomainEvent;
import com.fitsync.sharedkernel.DomainEventDispatcher;
import com.fitsync.training.domain.Exercise;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.ExerciseRepository;
import com.fitsync.training.domain.WorkoutSession;
import com.fitsync.training.domain.WorkoutSessionId;
import com.fitsync.training.domain.WorkoutSessionRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Simple stand-ins for the Training ports, so use cases are tested in plain Java: no database, no Spring. */
final class TrainingFakes {

    static final class InMemoryExerciseRepository implements ExerciseRepository {
        private final List<Exercise> exercises;

        InMemoryExerciseRepository(Exercise... exercises) {
            this.exercises = List.of(exercises);
        }

        @Override
        public List<Exercise> findAll() {
            return exercises;
        }

        @Override
        public Optional<Exercise> findById(ExerciseId id) {
            return exercises.stream().filter(exercise -> exercise.id().equals(id)).findFirst();
        }
    }

    /**
     * Keeps saved sessions in a map. Like a database, it hands out a fresh copy on every load, so a test notices a
     * handler that changes a session but forgets to save it.
     */
    static final class InMemoryWorkoutSessionRepository implements WorkoutSessionRepository {
        final Map<WorkoutSessionId, WorkoutSession> saved = new HashMap<>();
        final List<WorkoutSessionId> lockedForChange = new ArrayList<>();
        int saves;

        @Override
        public Optional<WorkoutSession> findById(WorkoutSessionId id) {
            return Optional.ofNullable(saved.get(id)).map(InMemoryWorkoutSessionRepository::copy);
        }

        @Override
        public Optional<WorkoutSession> findForChange(WorkoutSessionId id) {
            lockedForChange.add(id);
            return findById(id);
        }

        @Override
        public void save(WorkoutSession session) {
            saves++;
            saved.put(session.id(), copy(session));
        }

        private static WorkoutSession copy(WorkoutSession session) {
            var builder = WorkoutSession.builder(session.clientId(), session.startedAt())
                    .id(session.id())
                    .notes(session.notes().orElse(null));
            session.completedAt().ifPresent(builder::completedAt);
            session.exercises().forEach(exercise -> {
                builder.exercise(exercise.id(), exercise.exerciseId());
                exercise.sets().forEach(builder::set);
            });
            builder.history(session.history().done(), session.history().undone());   // like the log_command rows
            return builder.build();
        }
    }

    /** Writes down every published event instead of delivering it, so a test can check what was published. */
    static final class RecordingEventDispatcher implements DomainEventDispatcher {
        final List<DomainEvent> published = new ArrayList<>();

        @Override
        public void dispatch(DomainEvent event) {
            published.add(event);
        }
    }

    private TrainingFakes() {
    }
}
