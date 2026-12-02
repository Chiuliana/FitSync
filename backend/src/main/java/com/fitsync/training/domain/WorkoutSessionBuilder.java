package com.fitsync.training.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * <b>Builder pattern</b>: assembles a {@link WorkoutSession} step by step (FR-05; specification, section 8, pattern 1).
 * <p>
 * <b>The problem.</b> A session is a tree: the session holds exercises, each exercise holds sets. Some parts are
 * required (client, start time), many are optional (id, notes, completion time, any number of exercises and sets).
 * One constructor for all of that would take a long list of arguments, many of them {@code null}, and could not
 * express "these sets belong to that exercise" in a readable way. The same tree is needed in three places:
 * starting a workout, loading a session from the database, and building workout histories in the tests of the
 * progression engine (FR-09).
 * <p>
 * <b>The solution.</b> Each method sets one part and returns the builder, so the calls read like the workout:
 * <pre>{@code
 * WorkoutSession session = WorkoutSession.builder(clientId, startedAt)
 *         .notes("Leg day")
 *         .exercise(squat)
 *             .warmupSet(Reps.of(10), Weight.of("60"))
 *             .workingSet(Reps.of(5), Weight.of("100"), Rpe.of("8"))
 *         .exercise(legPress)
 *             .workingSet(Reps.of(12), Weight.of("180"), Rpe.of("8.5"))
 *         .build();
 * }</pre>
 * A set always goes to the exercise added just before it. {@link #build()} creates the session and checks its
 * rules in one place (in {@link WorkoutSession}'s constructor), so a half-built session can never be seen.
 * <p>
 * A builder builds one session only: the exercises it collected become part of that session, and sharing them
 * with a second session would let one session change the other.
 */
public final class WorkoutSessionBuilder {

    private final ClientId clientId;
    private final Instant startedAt;
    private WorkoutSessionId id = WorkoutSessionId.newId();
    private String notes;
    private Instant completedAt;
    private final List<SessionExercise> exercises = new ArrayList<>();
    private List<LogCommand> doneHistory = List.of();
    private List<LogCommand> undoneHistory = List.of();
    private boolean built;

    /** Use {@link WorkoutSession#builder}. */
    WorkoutSessionBuilder(ClientId clientId, Instant startedAt) {
        this.clientId = Objects.requireNonNull(clientId, "clientId must not be null");
        this.startedAt = Objects.requireNonNull(startedAt, "startedAt must not be null");
    }

    /** The id of an existing session; when not given, the session gets a new id. */
    public WorkoutSessionBuilder id(WorkoutSessionId id) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        return this;
    }

    public WorkoutSessionBuilder notes(String notes) {
        this.notes = notes;
        return this;
    }

    /** When the session was completed; when not given, the session is in progress. */
    public WorkoutSessionBuilder completedAt(Instant completedAt) {
        this.completedAt = Objects.requireNonNull(completedAt, "completedAt must not be null");
        return this;
    }

    /** Adds a new exercise; the sets that follow belong to it. */
    public WorkoutSessionBuilder exercise(ExerciseId exerciseId) {
        return exercise(SessionExerciseId.newId(), exerciseId);
    }

    /** Adds an existing exercise, keeping its id (used when loading a session from the database). */
    public WorkoutSessionBuilder exercise(SessionExerciseId id, ExerciseId exerciseId) {
        exercises.add(new SessionExercise(id, exerciseId));
        return this;
    }

    /** Adds a set to the exercise added last. */
    public WorkoutSessionBuilder set(SetEntry set) {
        if (exercises.isEmpty()) {
            throw new IllegalStateException("Add an exercise before adding its sets");
        }
        exercises.getLast().addSet(set);
        return this;
    }

    public WorkoutSessionBuilder workingSet(Reps reps, Weight weight, Rpe rpe) {
        return set(SetEntry.working(reps, weight, rpe));
    }

    public WorkoutSessionBuilder warmupSet(Reps reps, Weight weight) {
        return set(SetEntry.warmup(reps, weight));
    }

    /**
     * The undo/redo history of an existing session (FR-07), used when loading it from the database. The commands
     * are not executed again: the exercises and sets given to this builder already show their effect.
     *
     * @param doneLatestFirst   the actions in effect, the latest first
     * @param undoneLatestFirst the undone actions, the latest undone first
     */
    public WorkoutSessionBuilder history(List<LogCommand> doneLatestFirst, List<LogCommand> undoneLatestFirst) {
        this.doneHistory = List.copyOf(doneLatestFirst);
        this.undoneHistory = List.copyOf(undoneLatestFirst);
        return this;
    }

    /** Creates the session; can be called only once. */
    public WorkoutSession build() {
        if (built) {
            throw new IllegalStateException("This builder has already built its session");
        }
        built = true;
        var session = new WorkoutSession(id, clientId, startedAt, notes, completedAt);
        exercises.forEach(session::attach);
        session.restoreHistory(doneHistory, undoneHistory);
        return session;
    }
}
