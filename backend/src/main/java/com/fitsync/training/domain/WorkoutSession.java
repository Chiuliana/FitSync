package com.fitsync.training.domain;

import com.fitsync.sharedkernel.AggregateRoot;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * A workout: the exercises a client did in one visit to the gym, each with its sets (FR-05).
 * <p>
 * It is the aggregate root: the {@link SessionExercise}s and {@link SetEntry}s inside it are changed only through
 * its methods, so its rules hold for the whole cluster. A session is in progress until it is completed; a
 * completed session can no longer change, because the progression engine has already read it.
 * <p>
 * A session is created with {@link #builder}, both when a client starts a workout and when a session is loaded
 * from the database (see {@link WorkoutSessionBuilder}).
 * <p>
 * Every change to a set (add, edit, remove) is done through a {@link LogCommand} kept in the session's
 * {@link CommandHistory}, so it can be undone and redone (FR-07, Command pattern). Adding an exercise is not
 * undoable: FR-07 covers the logging of sets.
 * <p>
 * {@link #complete} ends the session and records a {@link WorkoutCompleted} event; the application layer publishes it
 * after saving (see {@code AggregateRoot}).
 */
public final class WorkoutSession extends AggregateRoot<WorkoutSessionId> {

    public static final int MAX_NOTES_LENGTH = 1000;

    private final ClientId clientId;
    private final Instant startedAt;
    private final String notes;         // null when there are none
    private Instant completedAt;        // null while the session is in progress
    private final List<SessionExercise> exercises = new ArrayList<>();
    private final CommandHistory history = new CommandHistory();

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

    /** Adds a set at the end of one of the session's exercises and returns the set's id; it can be undone. */
    public Result<SetEntryId> addSet(SessionExerciseId target, SetEntry set) {
        if (isCompleted()) {
            return Result.failure(TrainingErrors.WORKOUT_COMPLETED);
        }
        Objects.requireNonNull(set, "set must not be null");
        if (containsSet(set.id())) {
            throw new IllegalArgumentException("The set " + set.id() + " is already in this session");
        }
        if (findExercise(target).isEmpty()) {
            return Result.failure(TrainingErrors.SESSION_EXERCISE_NOT_FOUND);
        }
        history.perform(new AddSetLogCommand(target, set), this);
        return Result.success(set.id());
    }

    /**
     * Changes a set's values (reps, weight, RPE, warm-up) and keeps its id; it can be undone (FR-07).
     *
     * @param newValues the values to use; its own id is ignored
     */
    public Result<SetEntryId> editSet(SetEntryId setId, SetEntry newValues) {
        if (isCompleted()) {
            return Result.failure(TrainingErrors.WORKOUT_COMPLETED);
        }
        Objects.requireNonNull(newValues, "newValues must not be null");
        return findExerciseOfSet(setId)
                .map(found -> {
                    var before = found.sets().get(found.positionOf(setId));
                    history.perform(new EditSetLogCommand(found.id(), before, before.editedTo(newValues)), this);
                    return Result.success(setId);
                })
                .orElseGet(() -> Result.failure(TrainingErrors.SET_NOT_FOUND));
    }

    /** Removes a set from its exercise; it can be undone, and undo puts it back in the same place (FR-07). */
    public Result<SetEntryId> removeSet(SetEntryId setId) {
        if (isCompleted()) {
            return Result.failure(TrainingErrors.WORKOUT_COMPLETED);
        }
        return findExerciseOfSet(setId)
                .map(found -> {
                    int position = found.positionOf(setId);
                    history.perform(new RemoveSetLogCommand(found.id(), found.sets().get(position), position), this);
                    return Result.success(setId);
                })
                .orElseGet(() -> Result.failure(TrainingErrors.SET_NOT_FOUND));
    }

    /**
     * Completes the session (FR-05): from now on it cannot change, and the progression engine may read it (FR-09).
     * Records a {@link WorkoutCompleted} event.
     * <p>
     * The undo/redo history is emptied: a completed session can no longer undo, so keeping it would only fill the
     * database.
     *
     * @param now when the client completed it; not before the start
     */
    public Result<WorkoutCompleted> complete(Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        if (isCompleted()) {
            return Result.failure(TrainingErrors.WORKOUT_COMPLETED);
        }
        List<ExerciseId> trained = exercisesWithWorkingSets();
        if (trained.isEmpty()) {
            return Result.failure(TrainingErrors.WORKOUT_HAS_NO_WORKING_SET);
        }
        if (now.isBefore(startedAt)) {
            throw new IllegalArgumentException("A session cannot be completed before it started");
        }
        completedAt = now;
        history.clear();
        var event = new WorkoutCompleted(id(), clientId, trained, now);
        registerEvent(event);
        return Result.success(event);
    }

    /**
     * The heaviest weight of a working set of a catalogue exercise in this session, counting every time the exercise
     * was done; empty when it has no working set here (FR-08).
     */
    /** The working sets (no warm-ups) of one catalogue exercise in this session, in the order they were done. */
    public List<SetEntry> workingSets(ExerciseId exercise) {
        return exercises.stream()
                .filter(sessionExercise -> sessionExercise.exerciseId().equals(exercise))
                .flatMap(sessionExercise -> sessionExercise.sets().stream())
                .filter(set -> !set.isWarmup())
                .toList();
    }

    public Optional<Weight> heaviestWorkingWeight(ExerciseId exercise) {
        return exercises.stream()
                .filter(sessionExercise -> sessionExercise.exerciseId().equals(exercise))
                .flatMap(sessionExercise -> sessionExercise.sets().stream())
                .filter(set -> !set.isWarmup())
                .map(SetEntry::weight)
                .max(Weight::compareTo);
    }

    /** The catalogue exercises with at least one working set, in session order, without repeats. */
    private List<ExerciseId> exercisesWithWorkingSets() {
        return exercises.stream()
                .filter(exercise -> exercise.sets().stream().anyMatch(set -> !set.isWarmup()))
                .map(SessionExercise::exerciseId)
                .distinct()
                .toList();
    }

    /** Reverses the latest set change still in effect and returns it (FR-07). */
    public Result<LogCommand> undo() {
        if (isCompleted()) {
            return Result.failure(TrainingErrors.WORKOUT_COMPLETED);
        }
        if (!history.canUndo()) {
            return Result.failure(TrainingErrors.NOTHING_TO_UNDO);
        }
        return Result.success(history.undo(this));
    }

    /** Does again the latest undone set change and returns it (FR-07). */
    public Result<LogCommand> redo() {
        if (isCompleted()) {
            return Result.failure(TrainingErrors.WORKOUT_COMPLETED);
        }
        if (!history.canRedo()) {
            return Result.failure(TrainingErrors.NOTHING_TO_REDO);
        }
        return Result.success(history.redo(this));
    }

    /**
     * The exercise a {@link LogCommand} changes. Used only by the commands: the history replays them strictly in
     * order, so the exercise is always there; if it is not, that is a bug, not a client mistake.
     */
    SessionExercise exerciseToChange(SessionExerciseId id) {
        return findExercise(id).orElseThrow(
                () -> new IllegalStateException("The exercise " + id + " is not in the session " + id()));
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
        return findExerciseOfSet(id).isPresent();
    }

    /** Used only by {@link WorkoutSessionBuilder}: puts back the undo/redo history saved with the session. */
    void restoreHistory(List<LogCommand> doneLatestFirst, List<LogCommand> undoneLatestFirst) {
        history.restore(doneLatestFirst, undoneLatestFirst);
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

    /** Whether there is a set change to undo; the screen shows the undo button only then. */
    public boolean canUndo() {
        return !isCompleted() && history.canUndo();
    }

    /** Whether there is an undone set change to redo. */
    public boolean canRedo() {
        return !isCompleted() && history.canRedo();
    }

    /** How many working sets the session has; warm-ups do not count (FR-18, the coach's progress view). */
    public int workingSetCount() {
        return (int) workingSets().count();
    }

    /**
     * The training volume of the session: the sum of weight × reps over the working sets, in kg. Warm-ups are left
     * out: they prepare the body and would make a session look harder than it was.
     */
    public BigDecimal workingVolumeKg() {
        return workingSets().map(set -> set.weight().kg().multiply(BigDecimal.valueOf(set.reps().value())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private Stream<SetEntry> workingSets() {
        return exercises.stream().flatMap(exercise -> exercise.sets().stream()).filter(set -> !set.isWarmup());
    }

    public boolean isOwnedBy(ClientId client) {
        return clientId.equals(client);
    }

    /** The exercises in the order they were done; a read-only copy. */
    public List<SessionExercise> exercises() {
        return List.copyOf(exercises);
    }

    /** The exercise that holds the set with this id (a set id is unique in the whole session). */
    public Optional<SessionExercise> findExerciseOfSet(SetEntryId id) {
        return exercises.stream().filter(exercise -> exercise.containsSet(id)).findFirst();
    }

    /**
     * The undo/redo history, to read it (for example, to save it with the session). Only the session can add to it
     * or move through it: those methods are not public.
     */
    public CommandHistory history() {
        return history;
    }

    public Optional<SessionExercise> findExercise(SessionExerciseId id) {
        return exercises.stream().filter(exercise -> exercise.id().equals(id)).findFirst();
    }
}
