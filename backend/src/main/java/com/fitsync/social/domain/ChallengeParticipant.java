package com.fitsync.social.domain;

import java.util.Objects;

/**
 * A person in a challenge and their progress (FR-22). Part of the {@link Challenge} aggregate: it is changed only
 * through the challenge, so its rules (who may join, when progress counts) stay in one place.
 */
public final class ChallengeParticipant {

    private final UserId userId;
    private ParticipantStatus status;
    private int workouts;

    private ChallengeParticipant(UserId userId, ParticipantStatus status, int workouts) {
        this.userId = Objects.requireNonNull(userId, "userId must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");
        if (workouts < 0) {
            throw new IllegalArgumentException("workouts must not be negative");
        }
        if (status == ParticipantStatus.INVITED && workouts > 0) {
            throw new IllegalArgumentException("Only a participant who joined has progress");
        }
        this.workouts = workouts;
    }

    static ChallengeParticipant invited(UserId user) {
        return new ChallengeParticipant(user, ParticipantStatus.INVITED, 0);
    }

    static ChallengeParticipant joined(UserId user) {
        return new ChallengeParticipant(user, ParticipantStatus.JOINED, 0);
    }

    public static ChallengeParticipant reconstitute(UserId user, ParticipantStatus status, int workouts) {
        return new ChallengeParticipant(user, status, workouts);
    }

    void join() {
        status = ParticipantStatus.JOINED;
    }

    void countWorkout() {
        workouts++;
    }

    public boolean hasJoined() {
        return status == ParticipantStatus.JOINED;
    }

    /** Whether the participant reached the goal. */
    public boolean reached(ChallengeGoal goal) {
        return hasJoined() && workouts >= goal.workouts();
    }

    public UserId userId() {
        return userId;
    }

    public ParticipantStatus status() {
        return status;
    }

    /** The workouts counted for this challenge so far. */
    public int workouts() {
        return workouts;
    }
}
