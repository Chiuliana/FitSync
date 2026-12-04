package com.fitsync.training.domain;

import com.fitsync.sharedkernel.AggregateRoot;
import java.time.Instant;
import java.util.Objects;

/**
 * A client's best result of one {@link RecordKind kind} on one exercise (FR-08): the heaviest weight, the estimated
 * one-rep maximum or the volume of one workout.
 * <p>
 * The first time a client completes a workout with the exercise, the record is set quietly ({@link #first}): it is a
 * starting point, not an achievement, and a "New PR" for every exercise of the first workout would only be noise.
 * From then on, only a <b>strictly better</b> value beats it ({@link #tryToBeat}), and that records a
 * {@link PersonalRecordAchieved} event. The same weight for more reps beats the estimated 1RM, not the maximum
 * weight.
 */
public final class PersonalRecord extends AggregateRoot<PersonalRecordId> {

    private RecordValue value;
    private WorkoutSessionId sessionId;
    private Instant achievedAt;

    private PersonalRecord(PersonalRecordId id, RecordValue value, WorkoutSessionId sessionId, Instant achievedAt) {
        super(id);
        this.value = Objects.requireNonNull(value, "value must not be null");
        this.sessionId = Objects.requireNonNull(sessionId, "sessionId must not be null");
        this.achievedAt = Objects.requireNonNull(achievedAt, "achievedAt must not be null");
    }

    /** The starting record of one kind, the first time the client completed the exercise; no event. */
    public static PersonalRecord first(PersonalRecordId id, RecordValue value, WorkoutSessionId session, Instant at) {
        return new PersonalRecord(id, value, session, at);
    }

    /** The starting maximum-weight record. */
    public static PersonalRecord first(ClientId client, ExerciseId exercise, Weight weight, WorkoutSessionId session,
                                       Instant at) {
        return first(new PersonalRecordId(client, exercise, RecordKind.MAX_WEIGHT), RecordValue.of(weight), session, at);
    }

    /** A record loaded from the database. */
    public static PersonalRecord reconstitute(PersonalRecordId id, RecordValue value, WorkoutSessionId sessionId,
                                              Instant achievedAt) {
        return new PersonalRecord(id, value, sessionId, achievedAt);
    }

    /**
     * Replaces the record when {@code candidate} is strictly better, and records a {@link PersonalRecordAchieved}.
     *
     * @return whether the record was beaten
     */
    public boolean tryToBeat(RecordValue candidate, WorkoutSessionId session, Instant at) {
        Objects.requireNonNull(candidate, "candidate must not be null");
        if (candidate.compareTo(value) <= 0) {
            return false;
        }
        var previous = value;
        value = candidate;
        sessionId = Objects.requireNonNull(session, "session must not be null");
        achievedAt = Objects.requireNonNull(at, "at must not be null");
        registerEvent(new PersonalRecordAchieved(id().clientId(), id().exerciseId(), id().kind(), previous, candidate,
                session, at));
        return true;
    }

    /** A maximum weight as a candidate. */
    public boolean tryToBeat(Weight weight, WorkoutSessionId session, Instant at) {
        return tryToBeat(RecordValue.of(Objects.requireNonNull(weight, "weight must not be null")), session, at);
    }

    public RecordValue value() {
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
