package com.fitsync.training.domain;

import com.fitsync.sharedkernel.AggregateRoot;
import java.time.Instant;
import java.util.Objects;

/**
 * A client's best result of one kind on one exercise (FR-08); in Phase 1, the heaviest weight of a working set.
 * <p>
 * The first time a client completes a workout with the exercise, the record is set quietly ({@link #first}): it is a
 * starting point, not an achievement, and a "New PR" for every exercise of the first workout would only be noise.
 * From then on, only a <b>strictly heavier</b> weight beats it ({@link #tryToBeat}), and that records a
 * {@link PersonalRecordAchieved} event. The same weight for more reps is a different kind of record (estimated 1RM,
 * Phase 2).
 */
public final class PersonalRecord extends AggregateRoot<PersonalRecordId> {

    private Weight value;
    private WorkoutSessionId sessionId;
    private Instant achievedAt;

    private PersonalRecord(PersonalRecordId id, Weight value, WorkoutSessionId sessionId, Instant achievedAt) {
        super(id);
        this.value = Objects.requireNonNull(value, "value must not be null");
        this.sessionId = Objects.requireNonNull(sessionId, "sessionId must not be null");
        this.achievedAt = Objects.requireNonNull(achievedAt, "achievedAt must not be null");
    }

    /** The starting record of an exercise the client completed for the first time; no event. */
    public static PersonalRecord first(ClientId client, ExerciseId exercise, Weight weight, WorkoutSessionId session,
                                       Instant at) {
        return new PersonalRecord(new PersonalRecordId(client, exercise, RecordKind.MAX_WEIGHT), weight, session, at);
    }

    /** A record loaded from the database. */
    public static PersonalRecord reconstitute(PersonalRecordId id, Weight value, WorkoutSessionId sessionId,
                                              Instant achievedAt) {
        return new PersonalRecord(id, value, sessionId, achievedAt);
    }

    /**
     * Replaces the record when {@code weight} is strictly heavier, and records a {@link PersonalRecordAchieved}.
     *
     * @return whether the record was beaten
     */
    public boolean tryToBeat(Weight weight, WorkoutSessionId session, Instant at) {
        Objects.requireNonNull(weight, "weight must not be null");
        if (weight.compareTo(value) <= 0) {
            return false;
        }
        var previous = value;
        value = weight;
        sessionId = Objects.requireNonNull(session, "session must not be null");
        achievedAt = Objects.requireNonNull(at, "at must not be null");
        registerEvent(new PersonalRecordAchieved(id().clientId(), id().exerciseId(), id().kind(), previous, weight,
                session, at));
        return true;
    }

    public Weight value() {
        return value;
    }

    /** The workout in which the record was set. */
    public WorkoutSessionId sessionId() {
        return sessionId;
    }

    public Instant achievedAt() {
        return achievedAt;
    }
}
