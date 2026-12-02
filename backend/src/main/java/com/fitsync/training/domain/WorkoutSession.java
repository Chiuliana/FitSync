package com.fitsync.training.domain;

import com.fitsync.sharedkernel.AggregateRoot;
import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * A workout: the exercises a client did in one visit to the gym, each with its sets (FR-05).
 * <p>
 * It is the aggregate root: the {@link SessionExercise}s and {@link SetEntry}s inside it are changed only through
 * its methods, so its rules hold for the whole cluster. A session is in progress until it is completed; a
 * completed session can no longer change, because the progression engine has already read it.
 * <p>
 * A session is created with {@link #builder}, both when a client starts a workout and when a session is loaded
 * from the database (see {@link WorkoutSessionBuilder}).
 */
public final class WorkoutSession extends AggregateRoot<WorkoutSessionId> {

    public static final int MAX_NOTES_LENGTH = 1000;

    private final ClientId clientId;
    private final Instant startedAt;
    private final String notes;         // null when there are none
    private final Instant completedAt;  // null while the session is in progress
    private final List<SessionExercise> exercises = new ArrayList<>();

    /** Used only by {@link WorkoutSessionBuilder}. */
    WorkoutSession(WorkoutSessionId id, ClientId clientId, Instant startedAt, String notes, Instant completedAt) {
        super(id);
        this.clientId = Objects.requireNonNull(clientId, "clientId must not be null");
        this.startedAt = Objects.requireNonNull(startedAt, "startedAt must not be null");
        if (notes != null && notes.strip().length() > MAX_NOTES_LENGTH) {
            throw new IllegalArgumentException("Notes must have at most " + MAX_NOTES_LENGTH + " characters");
        }
        this.notes = notes == null || notes.isBlank() ? null : notes.strip();
        if (completedAt != null && completedAt.isBefore(startedAt)) {
            throw new IllegalArgumentException("A session cannot be completed before it started");
        }
        this.completedAt = completedAt;
    }

    /**
     * Starts building a session. The client and the start time are asked for here, not in optional builder
     * steps, so a session without them cannot even be written.
     */
    public static WorkoutSessionBuilder builder(ClientId clientId, Instant startedAt) {
        return new WorkoutSessionBuilder(clientId, startedAt);
    }

    /** Adds an exercise at the end of the session and returns its id, so sets can be added to it. */
    public Result<SessionExerciseId> addExercise(ExerciseId exerciseId) {
        if (isCompleted()) {
            return Result.failure(TrainingErrors.WORKOUT_COMPLETED);
        }
        var exercise = new SessionExercise(SessionExerciseId.newId(), exerciseId);
        exercises.add(exercise);
        return Result.success(exercise.id());
    }

    /** Adds a set at the end of one of the session's exercises and returns the set's id. */
    public Result<SetEntryId> addSet(SessionExerciseId target, SetEntry set) {
        if (isCompleted()) {
            return Result.failure(TrainingErrors.WORKOUT_COMPLETED);
        }
        Objects.requireNonNull(set, "set must not be null");
        if (containsSet(set.id())) {
            throw new IllegalArgumentException("The set " + set.id() + " is already in this session");
        }
        return findExercise(target)
                .map(exercise -> {
                    exercise.addSet(set);
                    return Result.success(set.id());
                })
                .orElseGet(() -> Result.failure(TrainingErrors.SESSION_EXERCISE_NOT_FOUND));
    }

    /** Used only by {@link WorkoutSessionBuilder}, which assembles the session before anyone else can see it. */
    void attach(SessionExercise exercise) {
        Objects.requireNonNull(exercise, "exercise must not be null");
        if (exercises.contains(exercise)) {
            throw new IllegalArgumentException("The exercise " + exercise.id() + " is already in this session");
        }
        exercise.sets().stream().filter(set -> containsSet(set.id())).findFirst().ifPresent(set -> {
            throw new IllegalArgumentException("The set " + set.id() + " is already in this session");
        });
        exercises.add(exercise);
    }

    /**
     * A set id is unique in the whole session, not only in its exercise: undo/redo (FR-07) finds a set by its id
     * alone, so two sets with the same id would make it change the wrong one.
     */
    private boolean containsSet(SetEntryId id) {
        return exercises.stream().flatMap(exercise -> exercise.sets().stream()).anyMatch(set -> set.id().equals(id));
    }

    public ClientId clientId() {
        return clientId;
    }

    public Instant startedAt() {
        return startedAt;
    }

    public Optional<String> notes() {
        return Optional.ofNullable(notes);
    }

    /** Empty while the session is in progress. */
    public Optional<Instant> completedAt() {
        return Optional.ofNullable(completedAt);
    }

    public boolean isCompleted() {
        return completedAt != null;
    }

    public boolean isOwnedBy(ClientId client) {
        return clientId.equals(client);
    }

    /** The exercises in the order they were done; a read-only copy. */
    public List<SessionExercise> exercises() {
        return List.copyOf(exercises);
    }

    public Optional<SessionExercise> findExercise(SessionExerciseId id) {
        return exercises.stream().filter(exercise -> exercise.id().equals(id)).findFirst();
    }
}
