package com.fitsync.training.application;

import com.fitsync.sharedkernel.DomainEvent;
import com.fitsync.sharedkernel.DomainEventDispatcher;
import com.fitsync.training.domain.ClientId;
import com.fitsync.training.domain.Exercise;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.ExerciseRepository;
import com.fitsync.training.domain.PersonalRecord;
import com.fitsync.training.domain.PersonalRecordId;
import com.fitsync.training.domain.PersonalRecordRepository;
import com.fitsync.training.domain.ProgressionSuggestion;
import com.fitsync.training.domain.ProgressionSuggestionId;
import com.fitsync.training.domain.ProgressionSuggestionRepository;
import com.fitsync.training.domain.SuggestionStatus;
import com.fitsync.training.domain.WorkoutSession;
import com.fitsync.training.domain.WorkoutSessionId;
import com.fitsync.training.domain.WorkoutSessionRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Simple stand-ins for the Training ports, so use cases are tested in plain Java: no database, no Spring. */
final class TrainingFakes {

    static final class InMemoryExerciseRepository implements ExerciseRepository {
        private final List<Exercise> exercises;

        InMemoryExerciseRepository(Exercise... exercises) {
            this.exercises = new java.util.ArrayList<>(List.of(exercises));
        }

        @Override
        public void save(Exercise exercise) {
            exercises.removeIf(existing -> existing.id().equals(exercise.id()));
            exercises.add(exercise);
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
        public List<WorkoutSession> findCompletedWithExercise(ClientId client, ExerciseId exercise, int limit) {
            return saved.values().stream()
                    .filter(session -> session.isOwnedBy(client) && session.isCompleted())
                    .filter(session -> session.exercises().stream().anyMatch(e -> e.exerciseId().equals(exercise)))
                    .sorted(Comparator.comparing((WorkoutSession session) -> session.completedAt().orElseThrow())
                            .reversed())
                    .limit(limit)
                    .map(InMemoryWorkoutSessionRepository::copy)
                    .toList();
        }

        @Override
        public List<WorkoutSession> findCompletedSince(ClientId client, Instant since) {
            return saved.values().stream()
                    .filter(s -> s.isOwnedBy(client) && s.completedAt().filter(at -> !at.isBefore(since)).isPresent())
                    .sorted(Comparator.comparing((WorkoutSession s) -> s.completedAt().orElseThrow()).reversed())
                    .map(InMemoryWorkoutSessionRepository::copy)
                    .toList();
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

    /** Keeps records in a map and, like a database, hands out a fresh copy on every load. */
    static final class InMemoryPersonalRecordRepository implements PersonalRecordRepository {
        final Map<PersonalRecordId, PersonalRecord> saved = new HashMap<>();

        @Override
        public Optional<PersonalRecord> findById(PersonalRecordId id) {
            return Optional.ofNullable(saved.get(id)).map(InMemoryPersonalRecordRepository::copy);
        }

        @Override
        public List<PersonalRecord> findByClient(ClientId client) {
            return saved.values().stream().filter(record -> record.id().clientId().equals(client))
                    .map(InMemoryPersonalRecordRepository::copy).toList();
        }

        @Override
        public void save(PersonalRecord record) {
            saved.put(record.id(), copy(record));
        }

        private static PersonalRecord copy(PersonalRecord record) {
            Instant at = record.achievedAt();
            return PersonalRecord.reconstitute(record.id(), record.value(), record.sessionId(), at);
        }
    }

    /**
     * Keeps suggestions in a map and, like a database, hands out a fresh copy on every load. Like the unique index of
     * migration V6, it refuses a second PROPOSED suggestion for the same client and exercise.
     */
    static final class InMemoryProgressionSuggestionRepository implements ProgressionSuggestionRepository {
        final Map<ProgressionSuggestionId, ProgressionSuggestion> saved = new HashMap<>();

        @Override
        public Optional<ProgressionSuggestion> findLatest(ClientId client, ExerciseId exercise) {
            return saved.values().stream()
                    .filter(s -> s.clientId().equals(client) && s.exerciseId().equals(exercise))
                    .max(Comparator.comparing(ProgressionSuggestion::createdAt))
                    .map(InMemoryProgressionSuggestionRepository::copy);
        }

        @Override
        public Optional<ProgressionSuggestion> findLatestForChange(ClientId client, ExerciseId exercise) {
            return findLatest(client, exercise);
        }

        @Override
        public Optional<ProgressionSuggestion> findForChange(ProgressionSuggestionId id) {
            return findById(id);
        }

        @Override
        public Optional<ProgressionSuggestion> findById(ProgressionSuggestionId id) {
            return Optional.ofNullable(saved.get(id)).map(InMemoryProgressionSuggestionRepository::copy);
        }

        @Override
        public List<ProgressionSuggestion> findProposedByClients(Collection<ClientId> clients) {
            return saved.values().stream()
                    .filter(s -> s.status() == SuggestionStatus.PROPOSED && clients.contains(s.clientId()))
                    .sorted(Comparator.comparing(ProgressionSuggestion::createdAt))
                    .map(InMemoryProgressionSuggestionRepository::copy)
                    .toList();
        }

        @Override
        public void save(ProgressionSuggestion suggestion) {
            boolean anotherProposed = suggestion.status() == SuggestionStatus.PROPOSED && saved.values().stream()
                    .anyMatch(s -> !s.id().equals(suggestion.id()) && s.status() == SuggestionStatus.PROPOSED
                            && s.clientId().equals(suggestion.clientId())
                            && s.exerciseId().equals(suggestion.exerciseId()));
            if (anotherProposed) {
                throw new IllegalStateException("Two PROPOSED suggestions for " + suggestion.exerciseId());
            }
            saved.put(suggestion.id(), copy(suggestion));
        }

        /** All the client's suggestions on the exercise, the oldest first. */
        List<ProgressionSuggestion> all(ClientId client, ExerciseId exercise) {
            return saved.values().stream()
                    .filter(s -> s.clientId().equals(client) && s.exerciseId().equals(exercise))
                    .sorted(Comparator.comparing(ProgressionSuggestion::createdAt))
                    .toList();
        }

        private static ProgressionSuggestion copy(ProgressionSuggestion s) {
            return ProgressionSuggestion.reconstitute(s.id(), s.clientId(), s.exerciseId(), s.target(), s.basedOn(),
                    s.createdAt(), s.status(), s.coachTarget().orElse(null), s.reviewedAt().orElse(null));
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
